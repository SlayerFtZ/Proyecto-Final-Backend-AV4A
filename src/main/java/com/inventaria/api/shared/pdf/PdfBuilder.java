package com.inventaria.api.shared.pdf;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.BaseFont;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfContentByte;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPCellEvent;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * Estilo común de todos los PDF de InventarIA, igual al de la app móvil
 * (paleta de Resources/Styles/Colors.xaml y tipografía Open Sans):
 * fondo suave, tarjeta azul con el dato principal, tablas con borde fino y etiquetas de severidad.
 * Los renderers de cada módulo solo deciden qué contenido va y en qué orden.
 */
public final class PdfBuilder {

    // ── Paleta de la app ────────────────────────────────────────────────────────
    private static final Color PRIMARY         = new Color(0x18, 0x5F, 0xA5);  // Primary: tarjeta de resumen
    private static final Color TERTIARY        = new Color(0x0C, 0x44, 0x7C);  // Tertiary: primario oscuro
    private static final Color NAVY            = new Color(0x04, 0x2C, 0x53);  // Navy: títulos y texto principal
    private static final Color PRIMARY_LIGHT   = new Color(0xB5, 0xD4, 0xF4);  // PrimaryLight: texto sobre azul
    private static final Color SURFACE         = new Color(0xE6, 0xF1, 0xFB);  // Surface: encabezados de tabla
    private static final Color PAGE_BACKGROUND = new Color(0xF5, 0xF9, 0xFE);  // PageBackground: fondo de página
    private static final Color CARD_BORDER     = new Color(0xD6, 0xE6, 0xF7);  // CardBorder: borde de tarjetas
    private static final Color TEXT_MUTED      = new Color(0x5F, 0x7A, 0x96);  // TextMuted: texto secundario

    /** Colores de severidad de la app (Critical, WarningText y Success con sus fondos). */
    public enum Tone {
        CRITICAL(new Color(0xA3, 0x2D, 0x2D), new Color(0xFC, 0xEB, 0xEB)),
        WARNING(new Color(0x85, 0x4F, 0x0B), new Color(0xFA, 0xEE, 0xDA)),
        SUCCESS(new Color(0x3B, 0x6D, 0x11), new Color(0xEA, 0xF3, 0xDE));

        private final Color text;
        private final Color background;

        Tone(Color text, Color background) {
            this.text = text;
            this.background = background;
        }
    }

    /**
     * Columna de una tabla; el ancho es relativo al de las demás columnas.
     * Si define {@code tone}, cada celda se pinta con el color que devuelva según su texto.
     */
    public record Column(String header, float width, boolean rightAligned, Function<String, Tone> tone) {

        public static Column left(String header, float width) {
            return new Column(header, width, false, null);
        }

        public static Column right(String header, float width) {
            return new Column(header, width, true, null);
        }

        public Column withTone(Function<String, Tone> toneOf) {
            return new Column(header, width, rightAligned, toneOf);
        }
    }

    // Proporción de la tarjeta azul: ancho del texto y del recuadro con el conteo, y relleno interior.
    private static final float HERO_TEXT_WIDTH = 4.5f;
    private static final float HERO_PILL_WIDTH = 1f;
    private static final float HERO_PADDING    = 14f;

    private static final Locale LOCALE = Locale.of("es", "MX");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMAT      = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final Document document;
    private final BaseFont regularFont;
    private final BaseFont semiboldFont;

    private PdfBuilder(Rectangle pageSize, String documentTitle) {
        this.regularFont  = loadFont("OpenSans-Regular.ttf");
        this.semiboldFont = loadFont("OpenSans-Semibold.ttf");
        this.document = new Document(pageSize, 36, 36, 40, 52);
        PdfWriter writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new PageEvent());
        document.addTitle(documentTitle);
        document.addCreator("InventarIA");
        document.open();
    }

    /** Hoja A4 vertical, para reportes con tablas anchas. */
    public static PdfBuilder a4(String documentTitle) {
        return new PdfBuilder(PageSize.A4, documentTitle);
    }

    /** Hoja A5 vertical, para comprobantes cortos. */
    public static PdfBuilder a5(String documentTitle) {
        return new PdfBuilder(PageSize.A5, documentTitle);
    }

    // ── contenido ───────────────────────────────────────────────────────────────

    /** Marca "InventarIA" y, debajo, el título del documento (como el título de cada pantalla de la app). */
    public PdfBuilder title(String text) {
        add(paragraph("InventarIA", font(10, PRIMARY, true), 0, 0));
        return add(paragraph(text, font(22, NAVY, true), 0, 2));
    }

    public PdfBuilder subtitle(String text) {
        return add(paragraph(text, font(9, TEXT_MUTED, false), 0, 0));
    }

    /**
     * Tarjeta azul con el dato principal, como la de detalle de venta de la app:
     * etiqueta clara arriba, valor grande y, opcionalmente, un recuadro oscuro a la derecha con un conteo.
     * {@code pillValue} y {@code pillLabel} son null cuando no hay recuadro.
     */
    public PdfBuilder heroCard(String label, String value, String pillValue, String pillLabel) {
        boolean withPill = pillValue != null;
        PdfPTable inner = new PdfPTable(withPill ? new float[] { HERO_TEXT_WIDTH, HERO_PILL_WIDTH } : new float[] { 1f });
        inner.setWidthPercentage(100);

        PdfPCell textCell = new PdfPCell();
        textCell.setBorder(Rectangle.NO_BORDER);
        textCell.addElement(paragraph(label, font(10, PRIMARY_LIGHT, false), 0, 0));
        textCell.addElement(paragraph(value, font(26, Color.WHITE, true), 0, 0));
        inner.addCell(textCell);

        if (withPill) {
            Phrase pill = new Phrase(18);
            pill.add(new Chunk(pillValue, font(16, Color.WHITE, true)));
            pill.add(new Chunk("\n", font(8, PRIMARY_LIGHT, false)));
            pill.add(new Chunk(pillLabel, font(8, PRIMARY_LIGHT, false)));
            PdfPCell pillCell = new PdfPCell(pill);
            pillCell.setBorder(Rectangle.NO_BORDER);
            pillCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            pillCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            inner.addCell(pillCell);
        }

        PdfPCell card = new PdfPCell(inner);
        card.setBorder(Rectangle.NO_BORDER);
        card.setPadding(HERO_PADDING);
        card.setCellEvent(new HeroBackground(withPill));

        PdfPTable outer = new PdfPTable(1);
        outer.setWidthPercentage(100);
        outer.setSpacingBefore(12);
        outer.setSpacingAfter(2);
        outer.addCell(card);
        return add(outer);
    }

    public PdfBuilder section(String text) {
        return add(paragraph(text, font(13, NAVY, true), 16, 2));
    }

    /** Texto libre dentro de una tarjeta blanca; respeta los saltos de línea (por ejemplo, el texto de la IA). */
    public PdfBuilder textCard(String text) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(12);
        for (String line : text.split("\\R")) {
            cell.addElement(paragraph(line.isBlank() ? " " : line, font(10, NAVY, false), 0, 1));
        }
        cell.setCellEvent(new RoundedBox(Color.WHITE, CARD_BORDER, 10));

        PdfPTable table = new PdfPTable(1);
        table.setWidthPercentage(100);
        table.setSpacingBefore(6);
        table.setSpacingAfter(2);
        table.addCell(cell);
        return add(table);
    }

    /** Mensaje atenuado, útil cuando una sección no tiene datos. */
    public PdfBuilder note(String text) {
        return add(paragraph(text, font(10, TEXT_MUTED, false), 4, 2));
    }

    public PdfBuilder table(List<Column> columns, List<String[]> rows) {
        float[] widths = new float[columns.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = columns.get(i).width();
        }
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        table.setSpacingBefore(6);
        table.setSpacingAfter(4);
        table.setHeaderRows(1);

        int last = columns.size() - 1;
        for (int c = 0; c <= last; c++) {
            Column column = columns.get(c);
            table.addCell(cell(column.header(), font(8.5f, TERTIARY, true), column.rightAligned(), SURFACE,
                    edges(c, last) | Rectangle.TOP | Rectangle.BOTTOM));
        }
        for (String[] row : rows) {
            for (int c = 0; c <= last; c++) {
                Column column = columns.get(c);
                Tone tone = column.tone() == null ? null : column.tone().apply(row[c]);
                PdfPCell cell = tone == null
                        ? cell(row[c], font(9, NAVY, false), column.rightAligned(), Color.WHITE,
                                edges(c, last) | Rectangle.BOTTOM)
                        : cell(row[c], font(9, tone.text, true), column.rightAligned(), tone.background,
                                edges(c, last) | Rectangle.BOTTOM);
                table.addCell(cell);
            }
        }
        return add(table);
    }

    /** Cierra el documento y devuelve los bytes del PDF. */
    public byte[] build() {
        document.close();
        return out.toByteArray();
    }

    // ── formato de valores ──────────────────────────────────────────────────────

    public static String money(BigDecimal amount) {
        return amount == null ? "-" : NumberFormat.getCurrencyInstance(LOCALE).format(amount);
    }

    public static String dateTime(LocalDateTime value) {
        return value == null ? "-" : value.format(DATE_TIME_FORMAT);
    }

    public static String date(LocalDate value) {
        return value == null ? "-" : value.format(DATE_FORMAT);
    }

    /** Texto o "-" cuando viene vacío (teléfono o correo sin capturar, por ejemplo). */
    public static String orDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    public static String plural(long count, String singular, String plural) {
        return count == 1 ? singular : plural;
    }

    // ── métodos auxiliares privados ─────────────────────────────────────────────

    private PdfBuilder add(Element element) {
        document.add(element);
        return this;
    }

    private Font font(float size, Color color, boolean bold) {
        return new Font(bold ? semiboldFont : regularFont, size, Font.NORMAL, color);
    }

    private static Paragraph paragraph(String text, Font font, float spacingBefore, float spacingAfter) {
        Paragraph p = new Paragraph(text, font);
        p.setSpacingBefore(spacingBefore);
        p.setSpacingAfter(spacingAfter);
        return p;
    }

    /** Bordes laterales solo en la primera y la última columna: la tabla queda con un contorno fino. */
    private static int edges(int column, int last) {
        int border = Rectangle.NO_BORDER;
        if (column == 0) {
            border |= Rectangle.LEFT;
        }
        if (column == last) {
            border |= Rectangle.RIGHT;
        }
        return border;
    }

    private static PdfPCell cell(String text, Font font, boolean rightAligned, Color background, int border) {
        PdfPCell cell = new PdfPCell(new Phrase(Objects.toString(text, ""), font));
        cell.setHorizontalAlignment(rightAligned ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBackgroundColor(background);
        cell.setBorder(border);
        cell.setBorderColor(CARD_BORDER);
        cell.setBorderWidth(0.75f);
        cell.setPaddingTop(5);
        cell.setPaddingBottom(6);
        cell.setPaddingLeft(7);
        cell.setPaddingRight(7);
        return cell;
    }

    /** Incrusta la fuente en el PDF; así se ve igual en cualquier lector y admite símbolos como "≤". */
    private static BaseFont loadFont(String fileName) {
        try (InputStream in = PdfBuilder.class.getResourceAsStream("/fonts/" + fileName)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró la fuente " + fileName);
            }
            return BaseFont.createFont(fileName, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, false, in.readAllBytes(), null);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la fuente " + fileName, e);
        }
    }

    /** Rectángulo de esquinas redondeadas detrás de una celda, como las tarjetas de la app. */
    private static final class RoundedBox implements PdfPCellEvent {

        private final Color fill;
        private final Color stroke;
        private final float radius;

        private RoundedBox(Color fill, Color stroke, float radius) {
            this.fill = fill;
            this.stroke = stroke;
            this.radius = radius;
        }

        @Override
        public void cellLayout(PdfPCell cell, Rectangle rect, PdfContentByte[] canvases) {
            PdfContentByte canvas = canvases[PdfPTable.BACKGROUNDCANVAS];
            canvas.saveState();
            canvas.setColorFill(fill);
            if (stroke != null) {
                canvas.setColorStroke(stroke);
                canvas.setLineWidth(0.75f);
            }
            canvas.roundRectangle(rect.getLeft(), rect.getBottom(), rect.getWidth(), rect.getHeight(), radius);
            if (stroke != null) {
                canvas.fillStroke();
            } else {
                canvas.fill();
            }
            canvas.restoreState();
        }
    }

    /**
     * Fondo de la tarjeta azul y, si hay conteo, del recuadro oscuro de la derecha.
     * Ambos se dibujan aquí, en orden, porque un evento propio de la celda interior quedaría detrás del azul.
     */
    private static final class HeroBackground implements PdfPCellEvent {

        private final boolean withPill;

        private HeroBackground(boolean withPill) {
            this.withPill = withPill;
        }

        @Override
        public void cellLayout(PdfPCell cell, Rectangle rect, PdfContentByte[] canvases) {
            PdfContentByte canvas = canvases[PdfPTable.BACKGROUNDCANVAS];
            canvas.saveState();
            canvas.setColorFill(PRIMARY);
            canvas.roundRectangle(rect.getLeft(), rect.getBottom(), rect.getWidth(), rect.getHeight(), 14);
            canvas.fill();
            if (withPill) {
                float innerWidth = rect.getWidth() - 2 * HERO_PADDING;
                float pillWidth = innerWidth * HERO_PILL_WIDTH / (HERO_TEXT_WIDTH + HERO_PILL_WIDTH);
                canvas.setColorFill(TERTIARY);
                canvas.roundRectangle(rect.getRight() - HERO_PADDING - pillWidth, rect.getBottom() + HERO_PADDING,
                        pillWidth, rect.getHeight() - 2 * HERO_PADDING, 9);
                canvas.fill();
            }
            canvas.restoreState();
        }
    }

    /** Fondo de la página (PageBackground de la app) y pie con la marca a la izquierda y el número de página. */
    private final class PageEvent extends PdfPageEventHelper {

        @Override
        public void onStartPage(PdfWriter writer, Document document) {
            Rectangle page = document.getPageSize();
            PdfContentByte canvas = writer.getDirectContentUnder();
            canvas.saveState();
            canvas.setColorFill(PAGE_BACKGROUND);
            canvas.rectangle(0, 0, page.getWidth(), page.getHeight());
            canvas.fill();
            canvas.restoreState();
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte canvas = writer.getDirectContent();
            float left = document.leftMargin();
            float right = document.getPageSize().getRight(document.rightMargin());
            float y = document.bottomMargin() - 24;

            canvas.saveState();
            canvas.setColorStroke(CARD_BORDER);
            canvas.setLineWidth(0.75f);
            canvas.moveTo(left, y + 14);
            canvas.lineTo(right, y + 14);
            canvas.stroke();
            canvas.restoreState();

            ColumnText.showTextAligned(canvas, Element.ALIGN_LEFT,
                    new Phrase("InventarIA", font(8, PRIMARY, true)), left, y, 0);
            ColumnText.showTextAligned(canvas, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), font(8, TEXT_MUTED, false)), right, y, 0);
        }
    }
}
