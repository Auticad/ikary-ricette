package com.ikary.multidb.service;

/** Database che ha servito una lettura. */
public enum DataOrigin {
    /** ikary_db su Docker: il database principale. */
    PRIMARY,
    /** altro_db: copia di riserva, in sola lettura. */
    RESERVE
}
