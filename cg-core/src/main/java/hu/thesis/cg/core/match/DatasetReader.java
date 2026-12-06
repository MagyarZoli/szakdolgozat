package hu.thesis.cg.core.match;

import hu.thesis.cg.core.io.Csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A metódus szintű adathalmaz CSV-jének olvasása párosításhoz.
 *
 * Az oszlopokat a fejlécbeli nevük alapján keresi, ezért a többi oszlop (metrikák, hibacímke) tetszőleges lehet.
 * Alapértelmezésben az OSA / SourceMeter oszlopneveit használja (LongName, Path, Line);
 * ha az adathalmaz más neveket használ, a Columns megadásával igazítható.
 */
public final class DatasetReader {

    /**
     * Az olvasott oszlopok nevei.
     */
    public record Columns(String id, String file, String line) {

        /**
         * Az OSA / SourceMeter oszlopnevei.
         */
        public static final Columns DEFAULT = new Columns("LongName", "Path", "Line");

        /**
         * Kompakt konstruktor.
         */
        public Columns {
            Objects.requireNonNull(id, "id");
        }
    }

    /** Az olvasott oszlopok. */
    private final Columns columns;
    /** Szűrők: oszlopnév → elvárt érték. */
    private final Map<String, String> filters;

    /**
     * Olvasó létrehozása.
     */
    public DatasetReader(Columns columns, Map<String, String> filters) {
        this.columns = Objects.requireNonNull(columns, "columns");
        this.filters = new LinkedHashMap<>(filters);
    }

    /**
     * A fájl beolvasása.
     */
    public List<MethodRef> read(Path csv) throws IOException {
        List<MethodRef> out = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(csv, StandardCharsets.UTF_8)) {
            String header = r.readLine();
            if (header == null) {
                return out;
            }
            if (header.startsWith("﻿")) {
                header = header.substring(1);
            }
            List<String> cols = Csv.parse(header);
            int id = require(cols, columns.id(), csv);
            int file = columns.file() == null ? -1 : cols.indexOf(columns.file());
            int line = columns.line() == null ? -1 : cols.indexOf(columns.line());
            Map<Integer, String> filterIdx = new LinkedHashMap<>();
            for (Map.Entry<String, String> f : filters.entrySet()) {
                filterIdx.put(require(cols, f.getKey(), csv), f.getValue());
            }

            String row;
            while ((row = r.readLine()) != null) {
                if (row.isBlank()) {
                    continue;
                }
                List<String> f = Csv.parse(row);
                if (!passes(f, filterIdx) || id >= f.size() || f.get(id).isBlank()) {
                    continue;
                }
                out.add(MethodRef.parse(f.get(id).trim(), get(f, file), parseLine(get(f, line))));
            }
        }
        return out;
    }


    /**
     * Megfelel-e a sor minden szűrőnek.
     */
    private static boolean passes(List<String> f, Map<Integer, String> filterIdx) {
        for (Map.Entry<Integer, String> e : filterIdx.entrySet()) {
            if (e.getKey() >= f.size() || !f.get(e.getKey()).equals(e.getValue())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Mező kiolvasása hibatűrően.
     *
     */
    private static String get(List<String> f, int idx) {
        return idx >= 0 && idx < f.size() ? f.get(idx) : null;
    }

    /**
     * Sorszám értelmezése.
     */
    private static int parseLine(String s) {
        try {
            return s == null ? -1 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Kötelező oszlop indexe.
     */
    private static int require(List<String> cols, String name, Path csv) throws IOException {
        int i = cols.indexOf(name);
        if (i < 0) {
            throw new IOException(csv + ": nincs '" + name + "' oszlop. Fejléc: " + cols);
        }
        return i;
    }





}
