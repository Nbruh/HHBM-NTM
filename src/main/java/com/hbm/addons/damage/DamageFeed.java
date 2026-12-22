package com.hbm.addons.damage;

public class DamageFeed {

    // Текущая сессия урона
    public static float total = 0;      // сумма всей серии
    public static float lastDamage = 0; // последний单个 удар
    public static long lastHitTime = 0;

    // Держим цифры 2 секунды после последнего удара, потом затухание за 1 секунду
    public static final long HOLD_MS = 2000;
    public static final long FADE_MS = 1000;

    public static void add(float damage) {
        if (damage <= 0) return;

        long now = System.currentTimeMillis();
        // Прошла целая сессия (держание + затухание) — начинаем сумму заново
        if (now - lastHitTime > HOLD_MS + FADE_MS) {
            total = 0;
        }
        total += damage;
        lastDamage = damage;
        lastHitTime = now;
    }

    // Активна ли сессия (что-то видно на экране)
    public static boolean isActive(long now) {
        return lastHitTime != 0 && now - lastHitTime <= HOLD_MS + FADE_MS;
    }

    // Прозрачность: 1.0 пока бьёшь, затем плавно к 0
    public static float getAlpha(long now) {
        long since = now - lastHitTime;
        if (since <= HOLD_MS) return 1.0f;
        float t = (since - HOLD_MS) / (float) FADE_MS;
        if (t >= 1.0f) return 0.0f;
        return 1.0f - t;
    }

    // Сброс после полного затухания — следующая серия начнётся с нуля
    public static void reset() {
        total = 0;
        lastDamage = 0;
        lastHitTime = 0;
    }

    public static String format(float dmg) {
        float r = Math.round(dmg * 10) / 10f;
        if (r == Math.rint(r)) return String.valueOf((int) r);
        return String.valueOf(r);
    }
}