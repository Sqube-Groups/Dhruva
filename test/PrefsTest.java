package com.sqube.dhruva;

import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PrefsTest {
    @Test public void placesComeBack() {
        List<Prefs.Place> back = Prefs.read(Prefs.write(Arrays.asList(new Prefs.Place("Car \"2\"", 12.97, 77.59), new Prefs.Place("ಮನೆ", -1, -2))));
        assertEquals(2, back.size());
        assertEquals("Car \"2\"", back.get(0).name);
        assertEquals("ಮನೆ", back.get(1).name);
        assertEquals(-2, back.get(1).lon, 0);
    }

    @Test public void damagedPlacesDoNotCrash() {
        assertEquals(0, Prefs.read("oops").size());
        assertEquals(1, Prefs.read("[{\"name\":\"a\",\"lat\":1,\"lon\":2},{\"name\":\"b\"}]").size());
        assertEquals(0, Prefs.read("[{\"name\":\"a\",\"lat\":100,\"lon\":2}]").size());
    }
}
