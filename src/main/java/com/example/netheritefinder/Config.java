package com.example.netheritefinder;

/** Cac gia tri nay la ngưỡng tự chọn (ban goc bi ma hoa nen khong biet). Chinh tuy y. */
public final class Config {
    public static volatile boolean enabled = true;
    public static volatile boolean tracers = true;

    /** So tick giua hai lan quet. */
    public static int scanIntervalTicks = 20;
    /** So hop toi da hien thi ("%s shown"). */
    public static int maxBoxes = 64;
    /** Do mo cua phan to mau (fill-opacity). */
    public static float fillOpacity = 0.25f;
    /** Highlight item netherite roi tren dat. */
    public static boolean highlightItems = true;

    private Config() {}
}
