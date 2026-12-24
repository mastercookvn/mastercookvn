import { zip } from "./zip";

/** Numbers stay numbers so the sheet can still be summed. */
export type SheetCell = string | number;

export type Sheet = {
  title: string;
  /** Second line under the title, e.g. the export date. */
  subtitle: string;
  columns: string[];
  rows: SheetCell[][];
};

export const XLSX_MIME =
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

const HEADER_ROW = 4;

const MIN_WIDTH = 10;

const MAX_WIDTH = 48;

/** Indexes into cellXfs in STYLES. */
const STYLE = {
  Title: 1,
  Subtitle: 2,
  Header: 3,
  Text: 4,
  Integer: 5,
  Decimal: 6,
} as const;

/** Black text, one grey header band and thin grey borders. */
const STYLES = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<numFmts count="2"><numFmt numFmtId="164" formatCode="#,##0"/><numFmt numFmtId="165" formatCode="#,##0.###"/></numFmts>
<fonts count="4">
<font><sz val="11"/><name val="Calibri"/><family val="2"/></font>
<font><b/><sz val="15"/><name val="Calibri"/><family val="2"/></font>
<font><sz val="10"/><color rgb="FF666666"/><name val="Calibri"/><family val="2"/></font>
<font><b/><sz val="11"/><name val="Calibri"/><family val="2"/></font>
</fonts>
<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFF2F2F2"/></patternFill></fill></fills>
<borders count="2"><border/><border><left style="thin"><color rgb="FFD0D0D0"/></left><right style="thin"><color rgb="FFD0D0D0"/></right><top style="thin"><color rgb="FFD0D0D0"/></top><bottom style="thin"><color rgb="FFD0D0D0"/></bottom><diagonal/></border></borders>
<cellStyleXfs count="1"><xf/></cellStyleXfs>
<cellXfs count="7">
<xf/>
<xf fontId="1" applyFont="1"/>
<xf fontId="2" applyFont="1"/>
<xf fontId="3" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
<xf borderId="1" applyBorder="1" applyAlignment="1"><alignment vertical="top" wrapText="1"/></xf>
<xf numFmtId="164" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>
<xf numFmtId="165" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment vertical="top"/></xf>
</cellXfs>
</styleSheet>`;

const escapeXml = (text: string) =>
  text
    // Control characters are not allowed in XML.
    .replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;");

function columnName(index: number): string {
  const letter = String.fromCharCode(65 + (index % 26));
  return index < 26 ? letter : columnName(Math.floor(index / 26) - 1) + letter;
}

function cellXml(ref: string, value: SheetCell, style?: number) {
  if (typeof value === "number") {
    const format =
      style ?? (Number.isInteger(value) ? STYLE.Integer : STYLE.Decimal);
    return `<c r="${ref}" s="${format}"><v>${value}</v></c>`;
  }
  return `<c r="${ref}" s="${style ?? STYLE.Text}" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>`;
}

function columnWidth(column: string, values: SheetCell[]) {
  const longest = Math.max(
    column.length,
    ...values.map((value) =>
      typeof value === "number"
        ? value.toLocaleString("vi-VN").length
        : value.length
    )
  );
  return Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, longest + 3));
}

function sheetXml({ title, subtitle, columns, rows }: Sheet) {
  const widths = columns.map((column, index) =>
    columnWidth(
      column,
      rows.map((row) => row[index] ?? "")
    )
  );
  const row = (number: number, cells: SheetCell[], style?: number) =>
    `<row r="${number}">${cells
      .map((value, index) =>
        cellXml(`${columnName(index)}${number}`, value, style)
      )
      .join("")}</row>`;
  const last = `${columnName(columns.length - 1)}${HEADER_ROW + rows.length}`;

  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<sheetPr><pageSetUpPr fitToPage="1"/></sheetPr>
<sheetViews><sheetView workbookViewId="0"><pane ySplit="${HEADER_ROW}" topLeftCell="A${HEADER_ROW + 1}" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews>
<sheetFormatPr defaultRowHeight="18" customHeight="1"/>
<cols>${widths.map((width, index) => `<col min="${index + 1}" max="${index + 1}" width="${width}" customWidth="1"/>`).join("")}</cols>
<sheetData>${row(1, [title], STYLE.Title)}${row(2, [subtitle], STYLE.Subtitle)}${row(HEADER_ROW, columns, STYLE.Header)}${rows.map((cells, index) => row(HEADER_ROW + 1 + index, cells)).join("")}</sheetData>
<autoFilter ref="A${HEADER_ROW}:${last}"/>
<pageMargins left="0.4" right="0.4" top="0.5" bottom="0.5" header="0.3" footer="0.3"/>
<pageSetup paperSize="9" orientation="landscape" fitToHeight="0"/>
</worksheet>`;
}

const CONTENT_TYPES = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>`;

const RELATIONSHIPS =
  "http://schemas.openxmlformats.org/officeDocument/2006/relationships";

const relationships = (targets: [type: string, target: string][]) =>
  `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">${targets
    .map(
      ([type, target], index) =>
        `<Relationship Id="rId${index + 1}" Type="${RELATIONSHIPS}/${type}" Target="${target}"/>`
    )
    .join("")}</Relationships>`;

/** Excel limits a tab name to 31 characters and forbids []:*?/\ in it. */
const sheetName = (title: string) =>
  title.replace(/[[\]:*?/\\]/g, " ").slice(0, 31);

function workbookXml({ title, columns, rows }: Sheet) {
  const name = escapeXml(sheetName(title));
  const lastColumn = columnName(columns.length - 1);
  return `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="${RELATIONSHIPS}">
<sheets><sheet name="${name}" sheetId="1" r:id="rId1"/></sheets>
<definedNames><definedName name="_xlnm._FilterDatabase" localSheetId="0" hidden="1">'${name.replaceAll("'", "''")}'!$A$${HEADER_ROW}:$${lastColumn}$${HEADER_ROW + rows.length}</definedName><definedName name="_xlnm.Print_Titles" localSheetId="0">'${name.replaceAll("'", "''")}'!$${HEADER_ROW}:$${HEADER_ROW}</definedName></definedNames>
</workbook>`;
}

/** A one-sheet .xlsx file: title, export date, then the table. */
export function buildWorkbook(sheet: Sheet) {
  return zip([
    { name: "[Content_Types].xml", content: CONTENT_TYPES },
    {
      name: "_rels/.rels",
      content: relationships([["officeDocument", "xl/workbook.xml"]]),
    },
    { name: "xl/workbook.xml", content: workbookXml(sheet) },
    {
      name: "xl/_rels/workbook.xml.rels",
      content: relationships([
        ["worksheet", "worksheets/sheet1.xml"],
        ["styles", "styles.xml"],
      ]),
    },
    { name: "xl/styles.xml", content: STYLES },
    { name: "xl/worksheets/sheet1.xml", content: sheetXml(sheet) },
  ]);
}
