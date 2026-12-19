package com.hospital.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Crisp resolution-independent Java2D vector icon library.
 */
public final class Icons {

    public enum Name {
        LOGO, DASHBOARD, PATIENTS, APPOINTMENTS, QUEUE, CONSULTATIONS,
        PHARMACY, BILLING, REPORTS, ADMIN, BELL, SUN, MOON, SEARCH,
        PLUS, CHECK, CLOSE, REFRESH, LOGOUT, LOCK, ARROW_RIGHT,
        EDIT, TRASH, HEART, STETHOSCOPE, CLOCK, SHIELD, DOWNLOAD,
        USER, CALENDAR, ALERT, ACTIVITY, FILTER
    }

    private Icons() {}

    public static Icon of(Name name, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                UiTheme.enableQuality(g2);
                g2.translate(x, y);
                draw(g2, name, size, color);
                g2.dispose();
            }
        };
    }

    public static void draw(Graphics2D g2, Name name, int s, Color color) {
        float w = Math.max(1.5f, s / 11f);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        float p = s / 24f;

        switch (name) {
            case LOGO -> {
                // Rounded medical cross badge
                g2.setPaint(new GradientPaint(0, 0, new Color(0x14B8A6), s, s, new Color(0x0284C7)));
                g2.fill(new RoundRectangle2D.Float(0, 0, s, s, s * 0.28f, s * 0.28f));
                g2.setColor(Color.WHITE);
                float cw = s * 0.18f;
                float cl = s * 0.52f;
                g2.fill(new RoundRectangle2D.Float((s - cw) / 2f, (s - cl) / 2f, cw, cl, cw * 0.4f, cw * 0.4f));
                g2.fill(new RoundRectangle2D.Float((s - cl) / 2f, (s - cw) / 2f, cl, cw, cw * 0.4f, cw * 0.4f));
            }
            case DASHBOARD -> {
                g2.draw(new RoundRectangle2D.Float(3 * p, 3 * p, 7.5f * p, 7.5f * p, 2 * p, 2 * p));
                g2.draw(new RoundRectangle2D.Float(13.5f * p, 3 * p, 7.5f * p, 5.5f * p, 2 * p, 2 * p));
                g2.draw(new RoundRectangle2D.Float(13.5f * p, 11.5f * p, 7.5f * p, 9.5f * p, 2 * p, 2 * p));
                g2.draw(new RoundRectangle2D.Float(3 * p, 13.5f * p, 7.5f * p, 7.5f * p, 2 * p, 2 * p));
            }
            case PATIENTS -> {
                g2.draw(new Ellipse2D.Float(8 * p, 4 * p, 8 * p, 8 * p));
                Path2D body = new Path2D.Float();
                body.moveTo(4 * p, 20 * p);
                body.curveTo(4 * p, 15.5f * p, 7.5f * p, 14 * p, 12 * p, 14 * p);
                body.curveTo(16.5f * p, 14 * p, 20 * p, 15.5f * p, 20 * p, 20 * p);
                g2.draw(body);
            }
            case USER -> {
                g2.draw(new Ellipse2D.Float(8.5f * p, 4 * p, 7 * p, 7 * p));
                g2.draw(new Arc2D.Float(4.5f * p, 13.5f * p, 15 * p, 12 * p, 0, 180, Arc2D.OPEN));
            }
            case APPOINTMENTS, CALENDAR -> {
                g2.draw(new RoundRectangle2D.Float(3 * p, 5 * p, 18 * p, 16 * p, 3 * p, 3 * p));
                g2.draw(new Line2D.Float(3 * p, 10 * p, 21 * p, 10 * p));
                g2.draw(new Line2D.Float(8 * p, 3 * p, 8 * p, 7 * p));
                g2.draw(new Line2D.Float(16 * p, 3 * p, 16 * p, 7 * p));
                g2.fill(new Ellipse2D.Float(7.5f * p, 13.5f * p, 2.2f * p, 2.2f * p));
                g2.fill(new Ellipse2D.Float(11.5f * p, 13.5f * p, 2.2f * p, 2.2f * p));
                g2.fill(new Ellipse2D.Float(15.5f * p, 13.5f * p, 2.2f * p, 2.2f * p));
            }
            case QUEUE -> {
                for (int i = 0; i < 3; i++) {
                    float yy = (6.5f + i * 5.5f) * p;
                    g2.fill(new Ellipse2D.Float(3.5f * p, yy - 1.2f * p, 2.4f * p, 2.4f * p));
                    g2.draw(new Line2D.Float(8.5f * p, yy, 20.5f * p, yy));
                }
            }
            case CONSULTATIONS, STETHOSCOPE -> {
                g2.draw(new Line2D.Float(12 * p, 4 * p, 12 * p, 20 * p));
                g2.draw(new Line2D.Float(4 * p, 12 * p, 20 * p, 12 * p));
                g2.draw(new RoundRectangle2D.Float(3 * p, 3 * p, 18 * p, 18 * p, 5 * p, 5 * p));
            }
            case PHARMACY -> {
                AffineTransform at = g2.getTransform();
                g2.rotate(Math.toRadians(-45), 12 * p, 12 * p);
                g2.draw(new RoundRectangle2D.Float(4 * p, 8 * p, 16 * p, 8 * p, 8 * p, 8 * p));
                g2.draw(new Line2D.Float(12 * p, 8 * p, 12 * p, 16 * p));
                g2.setTransform(at);
            }
            case BILLING -> {
                g2.draw(new RoundRectangle2D.Float(3 * p, 5.5f * p, 18 * p, 13 * p, 2.5f * p, 2.5f * p));
                g2.draw(new Line2D.Float(3 * p, 10 * p, 21 * p, 10 * p));
                g2.draw(new Line2D.Float(7 * p, 14.5f * p, 11 * p, 14.5f * p));
            }
            case REPORTS -> {
                g2.draw(new Line2D.Float(4 * p, 20 * p, 20 * p, 20 * p));
                g2.draw(new Line2D.Float(7 * p, 20 * p, 7 * p, 12 * p));
                g2.draw(new Line2D.Float(12 * p, 20 * p, 12 * p, 6 * p));
                g2.draw(new Line2D.Float(17 * p, 20 * p, 17 * p, 10 * p));
            }
            case ADMIN, SHIELD -> {
                Path2D sh = new Path2D.Float();
                sh.moveTo(12 * p, 3 * p);
                sh.lineTo(20 * p, 6.5f * p);
                sh.curveTo(20 * p, 13 * p, 16.5f * p, 18 * p, 12 * p, 21 * p);
                sh.curveTo(7.5f * p, 18 * p, 4 * p, 13 * p, 4 * p, 6.5f * p);
                sh.closePath();
                g2.draw(sh);
                g2.draw(new Line2D.Float(9 * p, 12 * p, 11.2f * p, 14.2f * p));
                g2.draw(new Line2D.Float(11.2f * p, 14.2f * p, 15.5f * p, 9.8f * p));
            }
            case BELL -> {
                Path2D bell = new Path2D.Float();
                bell.moveTo(6 * p, 17 * p);
                bell.lineTo(6 * p, 11 * p);
                bell.curveTo(6 * p, 6.5f * p, 8.5f * p, 4 * p, 12 * p, 4 * p);
                bell.curveTo(15.5f * p, 4 * p, 18 * p, 6.5f * p, 18 * p, 11 * p);
                bell.lineTo(18 * p, 17 * p);
                g2.draw(bell);
                g2.draw(new Line2D.Float(4 * p, 17 * p, 20 * p, 17 * p));
                g2.draw(new Arc2D.Float(10 * p, 17.5f * p, 4 * p, 3.5f * p, 180, 180, Arc2D.OPEN));
            }
            case SUN -> {
                g2.draw(new Ellipse2D.Float(7.5f * p, 7.5f * p, 9 * p, 9 * p));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4.0;
                    g2.draw(new Line2D.Float(
                            (float) ((12 + 7 * Math.cos(a)) * p), (float) ((12 + 7 * Math.sin(a)) * p),
                            (float) ((12 + 9.2 * Math.cos(a)) * p), (float) ((12 + 9.2 * Math.sin(a)) * p)));
                }
            }
            case MOON -> {
                Area moon = new Area(new Ellipse2D.Float(4 * p, 4 * p, 16 * p, 16 * p));
                moon.subtract(new Area(new Ellipse2D.Float(9 * p, 2 * p, 15 * p, 15 * p)));
                g2.fill(moon);
            }
            case SEARCH -> {
                g2.draw(new Ellipse2D.Float(4 * p, 4 * p, 12.5f * p, 12.5f * p));
                g2.draw(new Line2D.Float(15 * p, 15 * p, 20.5f * p, 20.5f * p));
            }
            case PLUS -> {
                g2.draw(new Line2D.Float(12 * p, 5 * p, 12 * p, 19 * p));
                g2.draw(new Line2D.Float(5 * p, 12 * p, 19 * p, 12 * p));
            }
            case CHECK -> {
                g2.draw(new Line2D.Float(5 * p, 12.5f * p, 10 * p, 17.5f * p));
                g2.draw(new Line2D.Float(10 * p, 17.5f * p, 19 * p, 7 * p));
            }
            case CLOSE -> {
                g2.draw(new Line2D.Float(6 * p, 6 * p, 18 * p, 18 * p));
                g2.draw(new Line2D.Float(18 * p, 6 * p, 6 * p, 18 * p));
            }
            case REFRESH -> {
                g2.draw(new Arc2D.Float(4 * p, 4 * p, 16 * p, 16 * p, 40, 290, Arc2D.OPEN));
                g2.draw(new Line2D.Float(16.5f * p, 4.5f * p, 19.5f * p, 7.5f * p));
                g2.draw(new Line2D.Float(16.5f * p, 7.5f * p, 19.5f * p, 7.5f * p));
            }
            case LOGOUT -> {
                g2.draw(new Line2D.Float(9 * p, 4 * p, 4.5f * p, 4 * p));
                g2.draw(new Line2D.Float(4.5f * p, 4 * p, 4.5f * p, 20 * p));
                g2.draw(new Line2D.Float(4.5f * p, 20 * p, 9 * p, 20 * p));
                g2.draw(new Line2D.Float(9 * p, 12 * p, 20 * p, 12 * p));
                g2.draw(new Line2D.Float(16 * p, 8 * p, 20 * p, 12 * p));
                g2.draw(new Line2D.Float(16 * p, 16 * p, 20 * p, 12 * p));
            }
            case LOCK -> {
                g2.draw(new RoundRectangle2D.Float(5 * p, 11 * p, 14 * p, 10 * p, 2.5f * p, 2.5f * p));
                g2.draw(new Arc2D.Float(8 * p, 4 * p, 8 * p, 10 * p, 0, 180, Arc2D.OPEN));
            }
            case ARROW_RIGHT -> {
                g2.draw(new Line2D.Float(5 * p, 12 * p, 19 * p, 12 * p));
                g2.draw(new Line2D.Float(13 * p, 6 * p, 19 * p, 12 * p));
                g2.draw(new Line2D.Float(13 * p, 18 * p, 19 * p, 12 * p));
            }
            case EDIT -> {
                Path2D pen = new Path2D.Float();
                pen.moveTo(4 * p, 20 * p);
                pen.lineTo(8 * p, 19 * p);
                pen.lineTo(19 * p, 8 * p);
                pen.lineTo(16 * p, 5 * p);
                pen.lineTo(5 * p, 16 * p);
                pen.closePath();
                g2.draw(pen);
            }
            case TRASH -> {
                g2.draw(new Line2D.Float(4 * p, 6 * p, 20 * p, 6 * p));
                g2.draw(new Line2D.Float(9 * p, 6 * p, 9 * p, 3.5f * p));
                g2.draw(new Line2D.Float(9 * p, 3.5f * p, 15 * p, 3.5f * p));
                g2.draw(new Line2D.Float(15 * p, 3.5f * p, 15 * p, 6 * p));
                g2.draw(new RoundRectangle2D.Float(6 * p, 6 * p, 12 * p, 14.5f * p, 2 * p, 2 * p));
            }
            case HEART, ACTIVITY -> {
                Path2D ecg = new Path2D.Float();
                ecg.moveTo(2.5f * p, 12.5f * p);
                ecg.lineTo(7 * p, 12.5f * p);
                ecg.lineTo(9.5f * p, 5.5f * p);
                ecg.lineTo(13 * p, 18.5f * p);
                ecg.lineTo(16 * p, 9.5f * p);
                ecg.lineTo(18 * p, 12.5f * p);
                ecg.lineTo(21.5f * p, 12.5f * p);
                g2.draw(ecg);
            }
            case CLOCK -> {
                g2.draw(new Ellipse2D.Float(3.5f * p, 3.5f * p, 17 * p, 17 * p));
                g2.draw(new Line2D.Float(12 * p, 7 * p, 12 * p, 12.5f * p));
                g2.draw(new Line2D.Float(12 * p, 12.5f * p, 16 * p, 14.5f * p));
            }
            case DOWNLOAD -> {
                g2.draw(new Line2D.Float(12 * p, 4 * p, 12 * p, 15 * p));
                g2.draw(new Line2D.Float(7.5f * p, 10.5f * p, 12 * p, 15 * p));
                g2.draw(new Line2D.Float(16.5f * p, 10.5f * p, 12 * p, 15 * p));
                g2.draw(new Line2D.Float(4.5f * p, 19.5f * p, 19.5f * p, 19.5f * p));
            }
            case ALERT -> {
                Path2D tri = new Path2D.Float();
                tri.moveTo(12 * p, 3.5f * p);
                tri.lineTo(21 * p, 19.5f * p);
                tri.lineTo(3 * p, 19.5f * p);
                tri.closePath();
                g2.draw(tri);
                g2.draw(new Line2D.Float(12 * p, 9 * p, 12 * p, 13.8f * p));
                g2.fill(new Ellipse2D.Float(11 * p, 15.8f * p, 2 * p, 2 * p));
            }
            case FILTER -> {
                Path2D f = new Path2D.Float();
                f.moveTo(3 * p, 5 * p);
                f.lineTo(21 * p, 5 * p);
                f.lineTo(14 * p, 13 * p);
                f.lineTo(14 * p, 19 * p);
                f.lineTo(10 * p, 17 * p);
                f.lineTo(10 * p, 13 * p);
                f.closePath();
                g2.draw(f);
            }
        }
    }
}
