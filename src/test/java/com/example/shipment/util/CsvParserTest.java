package com.example.shipment.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvParserTest {

    @Test
    void parsesPlainRows() throws IOException {
        List<List<String>> rows = CsvParser.parse(new StringReader("a,b,c\n1,2,3\n"));
        assertThat(rows).containsExactly(List.of("a", "b", "c"), List.of("1", "2", "3"));
    }

    @Test
    void handlesQuotesCommasNewlinesAndCrlf() throws IOException {
        String csv = "name,note\r\n\"Rao, K.\",\"said \"\"hi\"\"\"\r\n\"multi\nline\",x\r\n";
        List<List<String>> rows = CsvParser.parse(new StringReader(csv));
        assertThat(rows).hasSize(3);
        assertThat(rows.get(1)).containsExactly("Rao, K.", "said \"hi\"");
        assertThat(rows.get(2)).containsExactly("multi\nline", "x");
    }

    @Test
    void keepsEmptyFieldsAndSkipsBlankLines() throws IOException {
        List<List<String>> rows = CsvParser.parse(new StringReader("a,,c\n\n,\n"));
        assertThat(rows).containsExactly(List.of("a", "", "c"), List.of("", ""));
    }

    @Test
    void rejectsUnclosedQuote() {
        assertThatThrownBy(() -> CsvParser.parse(new StringReader("\"open,1\n")))
                .isInstanceOf(IOException.class);
    }
}
