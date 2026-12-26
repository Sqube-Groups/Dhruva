package com.sqube.dhruva;

/** Where the Sun is, from the time and place. Good to about 0.02 degrees. */
final class Sun {
    final double direction, height;

    private Sun(double direction, double height) {
        this.direction = direction;
        this.height = height;
    }

    static Sun at(double latitude, double longitude, long millis) {
        double d = millis / 86400000.0 - 10957.5 + 69 / 86400.0; // days since the start of 2000, with clock drift
        double mean = Math.toRadians(357.52911 + 0.98560028 * d), length = 280.46646 + 0.98564736 * d;
        double centre = 1.914602 * Math.sin(mean) + 0.019993 * Math.sin(2 * mean) + 0.000289 * Math.sin(3 * mean);
        double lon = Math.toRadians(length + centre - 0.00569), tilt = Math.toRadians(23.439291 - 0.00000036 * d);
        double rise = Math.atan2(Math.cos(tilt) * Math.sin(lon), Math.cos(lon)), dec = Math.asin(Math.sin(tilt) * Math.sin(lon));
        double days = millis / 86400000.0 - 10957.5;
        double hour = Math.toRadians(280.46061837 + 360.98564736629 * days + longitude) - rise, lat = Math.toRadians(latitude);
        double up = Math.asin(Math.sin(lat) * Math.sin(dec) + Math.cos(lat) * Math.cos(dec) * Math.cos(hour));
        double way = Math.atan2(-Math.sin(hour) * Math.cos(dec), Math.cos(lat) * Math.sin(dec) - Math.sin(lat) * Math.cos(dec) * Math.cos(hour));
        return new Sun(Angle.wrap(Math.toDegrees(way)), Math.toDegrees(up));
    }
}
