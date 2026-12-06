package hu.thesis.cg.builder.osa;

/**
 * Egy sor az OSA metódus szintű CSV-jéből; csak a gráfhoz szükséges oszlopok.
 *
 * <p>Az OSA ennél jóval több oszlopot ír (metrikák: LOC, McCC, NOI stb.); ezeket itt nem
 * használjuk, mert a metrikák a hibaadathalmazból jönnek.</p>
 *
 * @param longName az OSA {@code LongName} oszlopa, például {@code pkg.Cls.m(ILjava/lang/String;)V}
 * @param path     a forrásfájl útvonala, vagy {@code null}, ha üres
 * @param line     a metódus kezdősora, vagy {@code -1}, ha üres vagy nem szám
 */
record OsaMethod(String longName, String path, int line) {
}
