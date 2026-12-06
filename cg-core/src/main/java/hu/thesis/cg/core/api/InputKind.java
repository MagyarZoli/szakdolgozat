package hu.thesis.cg.core.api;

/**
 * A bemenet fajtája.
 *
 * <p>A CLI-n külön kapcsoló tartozik mindkettőhöz ({@code --bytecode} / {@code --source}), és
 * egyszerre csak az egyik adható meg, így a bemenet fajtája sosem kétértelmű. Minden builder a
 * {@link CallGraphBuilder#supportedInputs()} metódusban megmondja, melyiket fogadja el.</p>
 */
public enum InputKind {
    /** Lefordított bemenet: {@code .jar} fájl vagy {@code .class} fájlokat tartalmazó könyvtár (például Soot). */
    BYTECODE,
    /** Forráskód: {@code .java} fájlokat tartalmazó projektkönyvtár (például OSA). */
    SOURCE
}
