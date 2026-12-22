package com.tenpearls.contactmanagement.contact.entity;

/**
 * What kind of address an email is. Stored in the database as text (for example WORK),
 * so reordering these values later cannot change the meaning of existing rows.
 */
public enum EmailLabel {
    WORK,
    PERSONAL,
    OTHER
}
