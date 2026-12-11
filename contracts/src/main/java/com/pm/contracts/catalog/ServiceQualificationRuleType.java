package com.pm.contracts.catalog;

public enum ServiceQualificationRuleType {

    /**
     * At least one mapped skill must be verified.
     */
    ANY,

    /**
     * Every mapped skill must be verified.
     */
    ALL
}