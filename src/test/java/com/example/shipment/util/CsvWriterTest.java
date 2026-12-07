package com.example.shipment.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class CsvWriterTest {

    @Test
    void quotesFieldsThatNeedIt() {
        assertThat(CsvWriter.escape("Rao, K.")).isEqualTo("\"Rao, K.\"");
        assertThat(CsvWriter.escape("6\" pipe")).isEqualTo("\"6\"\" pipe\"");
        assertThat(CsvWriter.escape(null)).isEmpty();
    }

    @Test
    void defusesFormulasButNotNegativeNumbers() {
        assertThat(CsvWriter.escape("=HYPERLINK(\"x\")")).startsWith("\"'=");
        assertThat(CsvWriter.escape(new BigDecimal("-5"))).isEqualTo("-5");
    }

    @Test
    void buildsALine() {
        assertThat(CsvWriter.line(Arrays.asList("a", 1, null))).isEqualTo("a,1,\r\n");
    }
}
