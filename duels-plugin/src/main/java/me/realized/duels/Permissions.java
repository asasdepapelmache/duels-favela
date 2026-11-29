package me.realized.duels;

public final class Permissions {

    public static final String DUEL = "duels.duel";
    public static final String STATS = "duels.stats";
    public static final String STATS_OTHERS = STATS + ".others";
    public static final String TOGGLE = "duels.toggle";
    public static final String TOP = "duels.top";
    public static final String SPECTATE = "duels.spectate";
    public static final String SPEC_ANON = SPECTATE + ".anonymously";
    public static final String ADMIN = "duels.admin";
    public static final String TP_BYPASS = "duels.teleport.bypass";
    public static final String KIT = "duels.kits.%s";
    public static final String KIT_ALL = "duels.kits.*";
    public static final String KIT_SELECTING = "duels.use.kit-select";
    public static final String OWN_INVENTORY = "duels.use.own-inventory";
    public static final String ARENA_SELECTING = "duels.use.arena-select";
    public static final String ITEM_BETTING = "duels.use.item-betting";
    public static final String MONEY_BETTING = "duels.use.money-betting";
    public static final String SETTING_ALL = "duels.use.*";
    public static final String QUEUE = "duels.queue";
    public static final String PARTY = "duels.party";
    public static final String PARTY_LIST_OTHERS = PARTY + ".list.others";
    public static final String PARTY_TOGGLE = PARTY + ".toggle";
    // Create a party and invite players (premium).
    public static final String PARTY_CREATE = PARTY + ".create";
    // Accept invites and use member subcommands (everyone).
    public static final String PARTY_JOIN = PARTY + ".join";
    // Host tiers for party duels, by largest team size. Higher tiers include lower ones.
    public static final String PARTY_HOST_2V2 = PARTY + ".host.2v2";
    public static final String PARTY_HOST_3V3 = PARTY + ".host.3v3";
    public static final String PARTY_HOST_4V4 = PARTY + ".host.4v4";
    public static final String PARTY_HOST_LARGE = PARTY + ".host.large";

    private Permissions() {}
}
