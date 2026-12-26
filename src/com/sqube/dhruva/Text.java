package com.sqube.dhruva;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Numbers as people read them, and back. */
final class Text {
    private static final String[] WINDS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final String[] WORDS = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
    private static final Pattern PAIR = Pattern.compile("\\s*(-?\\d{1,2}(?:\\.\\d+)?)\\s*°?\\s*([NSns]?)\\s*[,;\\s]\\s*(-?\\d{1,3}(?:\\.\\d+)?)\\s*°?\\s*([EWew]?)\\s*");

    private Text() {}

    static String wind(double heading) {
        return WINDS[(int) Math.round(Angle.wrap(heading) / 45) % 8];
    }

    static String windWord(double heading) {
        return WORDS[(int) Math.round(Angle.wrap(heading) / 45) % 8];
    }

    static String place(double lat, double lon, boolean minutes) {
        return one(lat, minutes) + (lat < 0 ? " S" : " N") + ", " + one(lon, minutes) + (lon < 0 ? " W" : " E");
    }

    private static String one(double value, boolean minutes) {
        double v = Math.abs(value);
        if (!minutes) return String.format(Locale.US, "%.5f°", v);
        long s = Math.round(v * 3600);
        return String.format(Locale.US, "%d°%02d′%02d″", s / 3600, s / 60 % 60, s % 60);
    }

    /** Plain numbers for other apps: 12.97160,77.59460. */
    static String plain(double lat, double lon) {
        return String.format(Locale.US, "%.5f,%.5f", lat, lon);
    }

    static double[] parse(String typed) {
        Matcher m = PAIR.matcher(typed);
        if (!m.matches()) return null;
        double lat = Double.parseDouble(m.group(1)), lon = Double.parseDouble(m.group(3));
        if (m.group(2).equalsIgnoreCase("S")) lat = -Math.abs(lat);
        if (m.group(4).equalsIgnoreCase("W")) lon = -Math.abs(lon);
        return Math.abs(lat) > 90 || Math.abs(lon) > 180 ? null : new double[] {lat, lon};
    }

    static String height(double metres, boolean feet) {
        return Math.round(feet ? metres / 0.3048 : metres) + (feet ? " ft" : " m");
    }

    static String distance(double metres, boolean feet) {
        double big = feet ? metres / 1609.344 : metres / 1000;
        if (big < (feet ? 0.2 : 1)) return height(metres, feet);
        return String.format(Locale.US, big < 100 ? "%.1f" : "%.0f", big) + (feet ? " mi" : " km");
    }

    /** Height above the sea from a satellite sentence, or NaN. Android's own height can be 100 m off, as it ignores the shape of the Earth. */
    static double seaLevel(String nmea) {
        if (nmea == null || nmea.length() < 7 || !nmea.startsWith("GGA", 3)) return Double.NaN;
        String[] p = nmea.split(",");
        try {
            return p.length < 11 || p[6].equals("0") || p[6].isEmpty() || !p[10].equals("M") ? Double.NaN : Double.parseDouble(p[9]);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
