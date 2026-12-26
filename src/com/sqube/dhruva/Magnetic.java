package com.sqube.dhruva;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * The World Magnetic Model 2025 by NOAA and the British Geological Survey: the Earth's field at a place and time.
 * Android has its own copy, but older phones carry an outdated one.
 */
final class Magnetic {
    private static final int N = 12;
    private static final double EPOCH = 2025, EARTH = 6371.2, A = 6378.137, B = 6356.7523142;
    private final double[][] g = new double[N + 1][N + 1], h = new double[N + 1][N + 1];
    private final double[][] dg = new double[N + 1][N + 1], dh = new double[N + 1][N + 1];

    /** Angle from true to magnetic north in degrees, east is positive. Strengths are in microtesla. */
    static final class Field {
        final double declination, strength, level;

        Field(double declination, double strength, double level) {
            this.declination = declination;
            this.strength = strength;
            this.level = level;
        }
    }

    Magnetic(InputStream file) throws IOException {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(file, "US-ASCII"))) {
            in.readLine();
            for (String line; (line = in.readLine()) != null && !line.startsWith("9999"); ) {
                String[] p = line.trim().split("\\s+");
                int n = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]);
                g[n][m] = Double.parseDouble(p[2]);
                h[n][m] = Double.parseDouble(p[3]);
                dg[n][m] = Double.parseDouble(p[4]);
                dh[n][m] = Double.parseDouble(p[5]);
            }
        }
    }

    static double year(long millis) {
        return 1970 + millis / (365.2425 * 86400000.0);
    }

    Field at(double latitude, double longitude, double km, double year) {
        double t = Math.max(0, Math.min(6, year - EPOCH)); // the model ends in 2030; later it slowly gets worse
        double lat = Math.toRadians(Math.max(-89.99, Math.min(89.99, latitude))), lon = Math.toRadians(longitude);

        // From the height above the ellipsoid to the distance and angle from the centre of the Earth.
        double e2 = 1 - B * B / (A * A), bend = A / Math.sqrt(1 - e2 * Math.sin(lat) * Math.sin(lat));
        double out = (bend + km) * Math.cos(lat), up = (bend * (1 - e2) + km) * Math.sin(lat);
        double r = Math.hypot(out, up), round = Math.asin(up / r);

        double s = Math.sin(round), c = Math.cos(round);
        double[][] p = new double[N + 1][N + 1], dp = new double[N + 1][N + 1]; // Schmidt functions and slope by latitude
        p[0][0] = 1;
        double north = 0, east = 0, down = 0, ratio = (EARTH / r) * (EARTH / r);
        for (int n = 1; n <= N; n++) {
            ratio *= EARTH / r;
            for (int m = 0; m <= n; m++) {
                if (m == n) {
                    double k = n == 1 ? 1 : Math.sqrt((2.0 * n - 1) / (2.0 * n));
                    p[n][n] = k * c * p[n - 1][n - 1];
                    dp[n][n] = k * (c * dp[n - 1][n - 1] - s * p[n - 1][n - 1]);
                } else {
                    double root = Math.sqrt(n * n - m * m), before = n - 1 > m ? Math.sqrt((n - 1.0) * (n - 1) - m * m) : 0;
                    double p2 = n > 1 ? p[n - 2][m] : 0, dp2 = n > 1 ? dp[n - 2][m] : 0;
                    p[n][m] = ((2 * n - 1) * s * p[n - 1][m] - before * p2) / root;
                    dp[n][m] = ((2 * n - 1) * (s * dp[n - 1][m] + c * p[n - 1][m]) - before * dp2) / root;
                }
                double gt = g[n][m] + t * dg[n][m], ht = h[n][m] + t * dh[n][m];
                double cos = Math.cos(m * lon), sin = Math.sin(m * lon), both = gt * cos + ht * sin;
                north -= ratio * both * dp[n][m];
                east += ratio * m * (gt * sin - ht * cos) * p[n][m] / c;
                down -= ratio * (n + 1) * both * p[n][m];
            }
        }
        double tilt = round - lat, x = north * Math.cos(tilt) - down * Math.sin(tilt), z = north * Math.sin(tilt) + down * Math.cos(tilt);
        double level = Math.hypot(x, east);
        return new Field(Math.toDegrees(Math.atan2(east, x)), Math.hypot(level, z) / 1000, level / 1000);
    }
}
