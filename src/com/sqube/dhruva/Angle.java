package com.sqube.dhruva;

/** The maths of the dial: which way the phone points, and a needle that is calm at rest and quick in a turn. */
final class Angle {
    private Angle() {}

    /** 0 up to, but not including, 360. */
    static double wrap(double a) {
        double r = a % 360;
        if (r < 0) r += 360;
        return r >= 360 ? 0 : r;
    }

    /** The shortest turn from one direction to another, -180 to 180. Right is positive. */
    static double turn(double from, double to) {
        double d = wrap(to - from);
        return d > 180 ? d - 360 : d;
    }

    /** How the phone is held. Tilts are in degrees; heading is from magnetic north. */
    static final class Pose {
        double heading, right, top;
        boolean faceUp;
    }

    /**
     * Reads a rotation matrix from Android, for a screen turned by 0 to 3 quarters.
     * Flat, the heading is where the top of the screen points. Upright, it is where the back camera looks.
     */
    static void pose(float[] m, int quarters, Pose out) {
        double[] top = new double[3], right = new double[3];
        for (int row = 0; row < 3; row++) {
            double x = m[row * 3], y = m[row * 3 + 1];
            switch (quarters) {
                case 1: top[row] = -x; right[row] = y; break;
                case 2: top[row] = -y; right[row] = -x; break;
                case 3: top[row] = x; right[row] = -y; break;
                default: top[row] = y; right[row] = x;
            }
        }
        out.top = Math.toDegrees(Math.asin(clamp(top[2])));
        out.right = Math.toDegrees(Math.asin(clamp(right[2])));
        out.faceUp = m[8] > 0;
        double t = Math.max(0, Math.min(1, (out.top - 45) / 20)), camera = t * t * (3 - 2 * t);
        double flat = Math.max(1e-6, Math.hypot(top[0], top[1])), back = Math.max(1e-6, Math.hypot(m[2], m[5]));
        double east = (1 - camera) * top[0] / flat - camera * m[2] / back, north = (1 - camera) * top[1] / flat - camera * m[5] / back;
        out.heading = wrap(Math.toDegrees(Math.atan2(east, north)));
    }

    private static double clamp(double v) {
        return Math.max(-1, Math.min(1, v));
    }

    /** A "one euro" filter: strong smoothing at rest, little in a turn. It never goes the long way past north. */
    static final class Needle {
        private double at = Double.NaN, speed;

        void reset() {
            at = Double.NaN;
            speed = 0;
        }

        double step(double raw, double seconds) {
            if (Double.isNaN(at)) return at = wrap(raw);
            double dt = Math.max(0.001, Math.min(0.1, seconds)), off = turn(at, raw);
            // The gap to the reading, times the pull of the needle, is how fast it has to move.
            speed += weight(4, dt) * (off * 8 - speed);
            return at = wrap(at + off * weight(0.9 + 0.045 * Math.abs(speed), dt));
        }

        private static double weight(double hertz, double dt) {
            return 1 - Math.exp(-2 * Math.PI * hertz * dt);
        }
    }

    /** Says when the dial passes a mark. A hand that shakes on a mark does not make it rattle. */
    static final class Ticks {
        private final double every;
        private double last = Double.NaN;

        Ticks(double every) {
            this.every = every;
        }

        /** The mark just passed, or -1. */
        int pass(double heading) {
            if (Double.isNaN(last)) last = Math.round(heading / every) * every;
            double off = turn(wrap(last), heading);
            if (Math.abs(off) < every * 0.75) return -1;
            last = wrap(Math.round(heading / every) * every);
            return (int) last;
        }
    }

    /** A whole number that does not flicker between two values. */
    static int steady(int shown, double value) {
        return shown >= 0 && Math.abs(turn(shown, value)) < 0.65 ? shown : (int) wrap(Math.round(value));
    }
}
