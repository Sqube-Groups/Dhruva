package com.sqube.dhruva;

import static org.junit.Assert.*;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Random;
import org.junit.Test;

public class MathTest {
    /** All official test values that NOAA publishes with the model. */
    @Test public void magneticModelMatchesNoaa() throws Exception {
        Magnetic model = new Magnetic(new FileInputStream("assets/WMM2025.COF"));
        int rows = 0;
        for (String line : Files.readAllLines(Paths.get("test/WMM2025_TestValues.txt"))) {
            String[] p = line.trim().split("\\s+");
            if (p.length < 12) continue;
            double[] v = new double[p.length];
            for (int i = 0; i < p.length; i++) v[i] = Double.parseDouble(p[i]);
            Magnetic.Field f = model.at(v[2], v[3], v[1], v[0]);
            assertEquals(line, 0, Angle.turn(v[4], f.declination), 0.011);
            assertEquals(line, v[6], f.level * 1000, 0.2);
            assertEquals(line, v[10], f.strength * 1000, 0.2);
            rows++;
        }
        assertEquals(100, rows);
    }

    /** The example in the NREL solar position paper. */
    @Test public void sunMatchesNrel() {
        Sun s = Sun.at(39.742476, -105.1786, Instant.parse("2003-10-17T19:30:30Z").toEpochMilli());
        assertEquals(194.340, s.direction, 0.03);
        assertEquals(90 - 50.112, s.height, 0.05);
    }

    /** Device axes in the world (east, north, up), for a phone turned to a heading, then lifted, then rolled about its long side. */
    private static float[] held(double heading, double lift, double roll) {
        double h = Math.toRadians(heading), l = Math.toRadians(lift), r = Math.toRadians(roll);
        double[] y = {Math.sin(h) * Math.cos(l), Math.cos(h) * Math.cos(l), Math.sin(l)}, x = {Math.cos(h), -Math.sin(h), 0};
        double[] z = {-Math.sin(h) * Math.sin(l), -Math.cos(h) * Math.sin(l), Math.cos(l)};
        float[] m = new float[9];
        for (int i = 0; i < 3; i++) {
            m[i * 3] = (float) (x[i] * Math.cos(r) - z[i] * Math.sin(r));
            m[i * 3 + 1] = (float) y[i];
            m[i * 3 + 2] = (float) (z[i] * Math.cos(r) + x[i] * Math.sin(r));
        }
        return m;
    }

    @Test public void headingIsRightAtEveryTilt() {
        Angle.Pose p = new Angle.Pose();
        for (int h = 0; h < 360; h += 7) {
            for (int lift = -60; lift <= 120; lift += 5) {
                Angle.pose(held(h, lift, 0), 0, p);
                assertEquals("lift " + lift, 0, Angle.turn(h, p.heading), 0.01);
            }
            for (int roll = -80; roll <= 80; roll += 10) {
                Angle.pose(held(h, 20, roll), 0, p);
                assertEquals("roll " + roll, 0, Angle.turn(h, p.heading), 0.01);
            }
        }
    }

    @Test public void turnedScreensPointWithTheirOwnTop() {
        Angle.Pose p = new Angle.Pose();
        double[] top = {40, 310, 220, 130};
        for (int q = 0; q < 4; q++) {
            Angle.pose(held(40, 0, 0), q, p);
            assertEquals(0, Angle.turn(top[q], p.heading), 0.01);
        }
        Angle.pose(held(40, 10, 0), 0, p);
        assertEquals(10, p.top, 0.01);
        assertEquals(0, p.right, 0.01);
    }

    @Test public void turnTakesTheShortWay() {
        assertEquals(2, Angle.turn(359, 1), 1e-9);
        assertEquals(-2, Angle.turn(1, 359), 1e-9);
        assertEquals(180, Angle.turn(0, 180), 1e-9);
        assertEquals(0, Angle.wrap(-1e-18), 0);
        assertEquals(359, Angle.wrap(-1), 1e-9);
    }

    @Test public void needleIsCalmAtRestOverNorth() {
        Random dice = new Random(1);
        Angle.Needle n = new Angle.Needle();
        double low = 0, high = 0, sum = 0;
        for (int i = 0; i < 6000; i++) {
            double off = Angle.turn(0, n.step(Angle.wrap(dice.nextGaussian() * 0.5), 1 / 60.0));
            if (i < 300) continue;
            low = Math.min(low, off);
            high = Math.max(high, off);
            sum += off;
        }
        assertTrue("moves " + (high - low), high - low < 1.3);
        assertEquals(0, sum / 5700, 0.05);
    }

    @Test public void needleFollowsATurn() {
        Angle.Needle n = new Angle.Needle();
        n.step(300, 0);
        double at = 300;
        for (int i = 1; i <= 60; i++) at = n.step(Angle.wrap(300 + i * 2), 1 / 60.0); // 120 degrees in a second
        assertTrue("behind by " + Angle.turn(at, 60), Math.abs(Angle.turn(at, 60)) < 7);
        for (int i = 0; i < 60; i++) at = n.step(60, 1 / 60.0);
        assertEquals(60, at, 0.3);
        for (int rate : new int[] {30, 60, 120}) {
            Angle.Needle j = new Angle.Needle();
            j.step(10, 0);
            double end = 10;
            for (int i = 0; i < rate; i++) end = j.step(100, 1.0 / rate);
            assertEquals("at " + rate + " frames a second", 100, end, 0.7);
        }
    }

    @Test public void ticksDoNotRattle() {
        Angle.Ticks t = new Angle.Ticks(5);
        int n = 0;
        for (double a = 350; a <= 370; a += 0.5) if (t.pass(Angle.wrap(a)) >= 0) n++;
        assertEquals(4, n);
        t = new Angle.Ticks(5);
        for (int i = 0; i < 100; i++) assertEquals(-1, t.pass(i % 2 == 0 ? 2.4 : 2.6));
        assertEquals(10, Angle.steady(10, 10.6));
        assertEquals(11, Angle.steady(10, 10.7));
        assertEquals(0, Angle.steady(359, 359.8));
    }

    @Test public void textIsReadable() {
        assertEquals("N", Text.wind(359));
        assertEquals("SW", Text.wind(230));
        assertEquals("12.97160° N, 77.59460° E", Text.place(12.9716, 77.5946, false));
        assertEquals("33°52′08″ S, 151°12′33″ E", Text.place(-33.86882, 151.20929, true));
        assertEquals("13°00′00″ N, 0°00′00″ E", Text.place(12.99999, 0, true));
        assertEquals("950 m", Text.distance(950, false));
        assertEquals("1.2 km", Text.distance(1234, false));
        assertEquals("3.1 mi", Text.distance(5000, true));
        assertArrayEquals(new double[] {12.9716, 77.5946}, Text.parse("12.9716, 77.5946"), 0);
        assertArrayEquals(new double[] {-33.8, -151.2}, Text.parse("33.8° S 151.2° W"), 0);
        for (String bad : new String[] {"", "hello", "91, 10", "10, 181", "10"}) assertNull(bad, Text.parse(bad));
    }

    @Test public void heightIsAboveTheSea() {
        assertEquals(545.4, Text.seaLevel("$GPGGA,123519,4807.038,N,01131.000,E,1,08,0.9,545.4,M,46.9,M,,*47"), 0);
        for (String bad : new String[] {null, "", "$GPGGA,1,,,,,0,,,,M,,,,*47", "$GPRMC,1,2,3", "$GNGGA,1,2,3,4,5,1,8,9,abc,M,1,M,,*1"}) assertTrue(Double.isNaN(Text.seaLevel(bad)));
    }
}
