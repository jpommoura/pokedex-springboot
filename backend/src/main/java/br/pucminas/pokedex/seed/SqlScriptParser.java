package br.pucminas.pokedex.seed;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lê os comandos {@code INSERT INTO Tabela (colunas) VALUES (...), (...);} de um script SQL
 * e devolve as linhas de cada tabela como mapas coluna -> valor.
 * Não precisa de MySQL: o script é só usado como fonte de dados para o MongoDB.
 */
public final class SqlScriptParser {

    private static final Pattern INSERT = Pattern.compile(
            "INSERT\\s+INTO\\s+`?(\\w+)`?\\s*\\(([^)]*)\\)\\s*VALUES\\s*(.*?);",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private SqlScriptParser() {
    }

    /** Tabela -> lista de linhas (cada linha: coluna -> valor; NULL vira null). */
    public static Map<String, List<Map<String, String>>> parse(String sql) {
        Map<String, List<Map<String, String>>> tables = new LinkedHashMap<>();
        Matcher m = INSERT.matcher(sql);
        while (m.find()) {
            String table = m.group(1);
            List<String> columns = new ArrayList<>();
            for (String c : m.group(2).split(",")) {
                columns.add(c.replace("`", "").trim());
            }
            List<Map<String, String>> rows = tables.computeIfAbsent(table, k -> new ArrayList<>());
            for (List<String> values : tuples(m.group(3))) {
                if (values.size() != columns.size()) {
                    throw new IllegalArgumentException("Linha com " + values.size() + " valores em " + table
                            + ", esperado " + columns.size() + ": " + values);
                }
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < columns.size(); i++) row.put(columns.get(i), values.get(i));
                rows.add(row);
            }
        }
        return tables;
    }

    /** Separa "(1, 'Ash', 9), (2, 'Brock', 1)" em listas de valores, respeitando textos entre aspas. */
    static List<List<String>> tuples(String values) {
        List<List<String>> result = new ArrayList<>();
        List<String> current = null;
        StringBuilder token = new StringBuilder();
        boolean inString = false;
        boolean quoted = false;

        for (int i = 0; i < values.length(); i++) {
            char c = values.charAt(i);
            if (inString) {
                if (c == '\\' && i + 1 < values.length()) {
                    token.append(values.charAt(++i));
                } else if (c == '\'') {
                    if (i + 1 < values.length() && values.charAt(i + 1) == '\'') { // '' = aspas escapadas
                        token.append('\'');
                        i++;
                    } else {
                        inString = false;
                    }
                } else {
                    token.append(c);
                }
            } else if (c == '\'') {
                inString = true;
                quoted = true;
                token.setLength(0); // descarta espaços antes das aspas
            } else if (c == '(' && current == null) {
                current = new ArrayList<>();
            } else if ((c == ',' || c == ')') && current != null) {
                current.add(value(token, quoted));
                token.setLength(0);
                quoted = false;
                if (c == ')') {
                    result.add(current);
                    current = null;
                }
            } else if (current != null && !quoted) { // ignora espaços depois das aspas
                token.append(c);
            }
        }
        return result;
    }

    private static String value(StringBuilder token, boolean quoted) {
        if (quoted) return token.toString();
        String raw = token.toString().trim();
        return raw.equalsIgnoreCase("NULL") ? null : raw;
    }
}
