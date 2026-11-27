"""
Zero-dependency OpenXML (.xlsx) reader and writer for Jharkhand GK Question Bank.

Supports full UTF-8 Hindi Devanagari text, standard Microsoft Excel / Google Sheets /
LibreOffice Calc workbooks (both sharedStrings.xml and inlineStr cells), Excel serial
date conversion (YYYY-MM-DD), styled headers, and frozen header rows.
"""

from __future__ import annotations

import datetime as dt
import posixpath
import re
import zipfile
from pathlib import Path
from typing import Dict, List, Sequence, Tuple
from xml.etree import ElementTree as ET
from xml.sax.saxutils import escape

NS_MAIN = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
NS_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
NS_PKG_REL = "http://schemas.openxmlformats.org/package/2006/relationships"

COL_REF_RE = re.compile(r"^([A-Z]+)(\d+)$")


def col_index_to_letter(index: int) -> str:
    """Convert 1-based column index to Excel column letter (1 -> A, 27 -> AA)."""
    letters: List[str] = []
    n = index
    while n > 0:
        n, rem = divmod(n - 1, 26)
        letters.append(chr(65 + rem))
    return "".join(reversed(letters))


def col_letter_to_index(letters: str) -> int:
    """Convert Excel column letters to 0-based column index (A -> 0, B -> 1)."""
    result = 0
    for ch in letters:
        result = result * 26 + (ord(ch) - ord("A") + 1)
    return result - 1


def excel_serial_to_iso_date(value: str) -> str:
    """Convert an Excel numeric date serial (e.g. 46346) into YYYY-MM-DD."""
    try:
        serial = float(value)
        if 20000 <= serial <= 80000:
            origin = dt.date(1899, 12, 30)
            return (origin + dt.timedelta(days=int(round(serial)))).isoformat()
    except ValueError:
        pass
    return value


def _xml_text(elem: ET.Element | None) -> str:
    if elem is None:
        return ""
    return "".join(elem.itertext())


def read_xlsx_sheets(xlsx_path: Path) -> Dict[str, List[Tuple[int, List[str]]]]:
    """
    Read all worksheets from an .xlsx workbook.

    Returns a dict mapping worksheet name -> list of (1-based Excel row number, row cell strings).
    """
    if not xlsx_path.exists():
        raise FileNotFoundError(f"Workbook not found: {xlsx_path}")

    with zipfile.ZipFile(xlsx_path, "r") as zf:
        names = set(zf.namelist())

        # 1. Load shared strings table if present
        shared_strings: List[str] = []
        if "xl/sharedStrings.xml" in names:
            ss_root = ET.fromstring(zf.read("xl/sharedStrings.xml"))
            for si in ss_root.findall(f"{{{NS_MAIN}}}si"):
                shared_strings.append(_xml_text(si))

        # 2. Load date style indices from styles.xml if present
        date_style_indices: set[int] = set()
        if "xl/styles.xml" in names:
            styles_root = ET.fromstring(zf.read("xl/styles.xml"))
            custom_date_numfmts: set[int] = set()
            numfmts = styles_root.find(f"{{{NS_MAIN}}}numFmts")
            if numfmts is not None:
                for nf in numfmts.findall(f"{{{NS_MAIN}}}numFmt"):
                    fmt_code = (nf.attrib.get("formatCode") or "").lower()
                    if any(tok in fmt_code for tok in ("yy", "dd", "mm")):
                        try:
                            custom_date_numfmts.add(int(nf.attrib.get("numFmtId", "-1")))
                        except ValueError:
                            pass
            cell_xfs = styles_root.find(f"{{{NS_MAIN}}}cellXfs")
            if cell_xfs is not None:
                for idx, xf in enumerate(cell_xfs.findall(f"{{{NS_MAIN}}}xf")):
                    try:
                        num_fmt_id = int(xf.attrib.get("numFmtId", "0"))
                    except ValueError:
                        num_fmt_id = 0
                    if num_fmt_id in range(14, 23) or num_fmt_id in custom_date_numfmts:
                        date_style_indices.add(idx)

        # 3. Map workbook relationship IDs to sheet target paths
        rel_map: Dict[str, str] = {}
        rels_root = ET.fromstring(zf.read("xl/_rels/workbook.xml.rels"))
        for rel in rels_root.findall(f"{{{NS_PKG_REL}}}Relationship"):
            rid = rel.attrib.get("Id", "")
            target = rel.attrib.get("Target", "")
            if target.startswith("/"):
                rel_map[rid] = target.lstrip("/")
            else:
                rel_map[rid] = posixpath.normpath(posixpath.join("xl", target))

        # 4. Read sheet definitions from workbook.xml
        wb_root = ET.fromstring(zf.read("xl/workbook.xml"))
        sheets_node = wb_root.find(f"{{{NS_MAIN}}}sheets")
        if sheets_node is None:
            raise ValueError("Invalid Excel workbook: missing <sheets> definition.")

        result: Dict[str, List[Tuple[int, List[str]]]] = {}
        for sheet in sheets_node.findall(f"{{{NS_MAIN}}}sheet"):
            sheet_name = sheet.attrib.get("name", "")
            rid = sheet.attrib.get(f"{{{NS_REL}}}id", "")
            target_path = rel_map.get(rid)
            if not target_path or target_path not in names:
                continue

            sheet_root = ET.fromstring(zf.read(target_path))
            sheet_data = sheet_root.find(f"{{{NS_MAIN}}}sheetData")
            rows_out: List[Tuple[int, List[str]]] = []
            if sheet_data is None:
                result[sheet_name] = rows_out
                continue

            for row_idx_fallback, row_el in enumerate(
                sheet_data.findall(f"{{{NS_MAIN}}}row"), start=1
            ):
                row_num = int(row_el.attrib.get("r", str(row_idx_fallback)))
                row_cells: Dict[int, str] = {}
                max_col = -1
                seq_col = 0

                for cell in row_el.findall(f"{{{NS_MAIN}}}c"):
                    ref = cell.attrib.get("r", "")
                    match = COL_REF_RE.match(ref)
                    if match:
                        col_idx = col_letter_to_index(match.group(1))
                    else:
                        col_idx = seq_col
                    seq_col = col_idx + 1
                    max_col = max(max_col, col_idx)

                    cell_type = cell.attrib.get("t", "")
                    style_idx = int(cell.attrib.get("s", "-1")) if cell.attrib.get("s") else -1

                    if cell_type == "inlineStr":
                        val = _xml_text(cell.find(f"{{{NS_MAIN}}}is"))
                    elif cell_type == "s":
                        v_el = cell.find(f"{{{NS_MAIN}}}v")
                        if v_el is not None and v_el.text is not None:
                            s_idx = int(v_el.text)
                            val = shared_strings[s_idx] if 0 <= s_idx < len(shared_strings) else ""
                        else:
                            val = ""
                    elif cell_type == "b":
                        v_el = cell.find(f"{{{NS_MAIN}}}v")
                        val = "TRUE" if (v_el is not None and v_el.text == "1") else "FALSE"
                    else:
                        v_el = cell.find(f"{{{NS_MAIN}}}v")
                        val = v_el.text if (v_el is not None and v_el.text is not None) else ""
                        if style_idx in date_style_indices and val:
                            val = excel_serial_to_iso_date(val)

                    row_cells[col_idx] = val.strip()

                if max_col >= 0:
                    dense_row = [row_cells.get(c, "") for c in range(max_col + 1)]
                    if any(cell != "" for cell in dense_row):
                        rows_out.append((row_num, dense_row))

            result[sheet_name] = rows_out

    return result


def write_xlsx_workbook(
    xlsx_path: Path,
    sheets: Sequence[Tuple[str, Sequence[str], Sequence[Sequence[object]]]],
) -> None:
    """
    Create a clean, Excel-compatible .xlsx workbook with styled emerald header rows,
    frozen top panes, auto-sized column widths, and full UTF-8 Hindi Devanagari text.

    `sheets` is a sequence of (sheet_name, headers, rows).
    """
    xlsx_path.parent.mkdir(parents=True, exist_ok=True)

    # Content Types
    sheet_overrides = "".join(
        f'<Override PartName="/xl/worksheets/sheet{i}.xml" '
        'ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>'
        for i in range(1, len(sheets) + 1)
    )
    content_types_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
        '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
        '<Default Extension="xml" ContentType="application/xml"/>'
        '<Override PartName="/xl/workbook.xml" '
        'ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>'
        '<Override PartName="/xl/styles.xml" '
        'ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>'
        f"{sheet_overrides}"
        "</Types>"
    )

    root_rels_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        '<Relationship Id="rId1" '
        'Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" '
        'Target="xl/workbook.xml"/>'
        "</Relationships>"
    )

    wb_sheet_tags = "".join(
        f'<sheet name="{escape(name)}" sheetId="{i}" r:id="rId{i}"/>'
        for i, (name, _, _) in enumerate(sheets, start=1)
    )
    workbook_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" '
        'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">'
        f"<sheets>{wb_sheet_tags}</sheets>"
        "</workbook>"
    )

    wb_rels_tags = "".join(
        f'<Relationship Id="rId{i}" '
        'Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" '
        f'Target="worksheets/sheet{i}.xml"/>'
        for i in range(1, len(sheets) + 1)
    )
    wb_rels_tags += (
        f'<Relationship Id="rId{len(sheets) + 1}" '
        'Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" '
        'Target="styles.xml"/>'
    )
    workbook_rels_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
        f"{wb_rels_tags}"
        "</Relationships>"
    )

    # Styles: style 0 = wrapped body text, style 1 = bold white on Sal Emerald (#145A32) header
    styles_xml = (
        '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
        '<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
        "<fonts count=\"2\">"
        '<font><sz val="11"/><name val="Calibri"/></font>'
        '<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>'
        "</fonts>"
        "<fills count=\"3\">"
        '<fill><patternFill patternType="none"/></fill>'
        '<fill><patternFill patternType="gray125"/></fill>'
        '<fill><patternFill patternType="solid"><fgColor rgb="FF145A32"/><bgColor indexed="64"/></patternFill></fill>'
        "</fills>"
        "<borders count=\"2\">"
        "<border><left/><right/><top/><bottom/><diagonal/></border>"
        '<border><left style="thin"><color rgb="FFD0D7D2"/></left>'
        '<right style="thin"><color rgb="FFD0D7D2"/></right>'
        '<top style="thin"><color rgb="FFD0D7D2"/></top>'
        '<bottom style="thin"><color rgb="FFD0D7D2"/></bottom><diagonal/></border>'
        "</borders>"
        '<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>'
        '<cellXfs count="2">'
        '<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyAlignment="1" applyBorder="1">'
        '<alignment vertical="top" wrapText="1"/></xf>'
        '<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyAlignment="1" applyBorder="1">'
        '<alignment horizontal="center" vertical="center" wrapText="1"/></xf>'
        "</cellXfs>"
        "</styleSheet>"
    )

    with zipfile.ZipFile(xlsx_path, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        zf.writestr("[Content_Types].xml", content_types_xml.encode("utf-8"))
        zf.writestr("_rels/.rels", root_rels_xml.encode("utf-8"))
        zf.writestr("xl/workbook.xml", workbook_xml.encode("utf-8"))
        zf.writestr("xl/_rels/workbook.xml.rels", workbook_rels_xml.encode("utf-8"))
        zf.writestr("xl/styles.xml", styles_xml.encode("utf-8"))

        for idx, (_, headers, rows) in enumerate(sheets, start=1):
            col_widths: List[str] = []
            for c_i, h in enumerate(headers, start=1):
                width = 36 if any(k in h for k in ("Question_", "Explanation_")) else (
                    22 if "Option_" in h else 18
                )
                col_widths.append(f'<col min="{c_i}" max="{c_i}" width="{width}" customWidth="1"/>')

            row_xml_parts: List[str] = []
            # Header row (row 1)
            header_cells = []
            for c_i, h in enumerate(headers, start=1):
                ref = f"{col_index_to_letter(c_i)}1"
                header_cells.append(
                    f'<c r="{ref}" t="inlineStr" s="1"><is><t>{escape(str(h))}</t></is></c>'
                )
            row_xml_parts.append(f'<row r="1" ht="26" customHeight="1">{"".join(header_cells)}</row>')

            # Data rows (row 2+)
            for r_offset, row in enumerate(rows, start=2):
                cells_xml = []
                for c_i in range(1, len(headers) + 1):
                    val = "" if c_i - 1 >= len(row) or row[c_i - 1] is None else str(row[c_i - 1])
                    ref = f"{col_index_to_letter(c_i)}{r_offset}"
                    cells_xml.append(
                        f'<c r="{ref}" t="inlineStr" s="0"><is><t xml:space="preserve">{escape(val)}</t></is></c>'
                    )
                row_xml_parts.append(f'<row r="{r_offset}">{"".join(cells_xml)}</row>')

            sheet_xml = (
                '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                '<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">'
                '<sheetViews><sheetView workbookViewId="0">'
                '<pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>'
                "</sheetView></sheetViews>"
                f'<cols>{"".join(col_widths)}</cols>'
                f'<sheetData>{"".join(row_xml_parts)}</sheetData>'
                "</worksheet>"
            )
            zf.writestr(f"xl/worksheets/sheet{idx}.xml", sheet_xml.encode("utf-8"))
