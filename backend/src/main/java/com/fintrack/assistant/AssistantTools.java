package com.fintrack.assistant;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.category.TransactionType;
import com.fintrack.dashboard.DashboardDtos.BalanceSummary;
import com.fintrack.dashboard.DashboardService;
import com.fintrack.transaction.TransactionRepository;

/**
 * The functions Gemini may call. They only read data, and always of the user
 * id given by the backend (taken from the JWT); the model can only choose
 * dates and a category name.
 */
@Component
public class AssistantTools {

    static final String GET_BALANCE = "getBalance";
    static final String GET_EXPENSES_BY_CATEGORY = "getExpensesByCategory";
    static final int MAX_EXPENSES = 20;

    private final DashboardService dashboard;
    private final CategoryRepository categories;
    private final TransactionRepository transactions;

    public AssistantTools(DashboardService dashboard, CategoryRepository categories,
            TransactionRepository transactions) {
        this.dashboard = dashboard;
        this.categories = categories;
        this.transactions = transactions;
    }

    /** Function declarations sent to Gemini (OpenAPI subset). */
    public List<Map<String, Object>> declarations() {
        Map<String, Object> from = Map.of("type", "string",
            "description", "Fecha inicial incluida, formato YYYY-MM-DD. Omitir para no limitar.");
        Map<String, Object> to = Map.of("type", "string",
            "description", "Fecha final incluida, formato YYYY-MM-DD. Omitir para no limitar.");
        Map<String, Object> category = Map.of("type", "string",
            "description", "Nombre de una categoría de gasto: Alimentación, Transporte, Vivienda, Servicios, "
                + "Entretenimiento, Salud u Otros gastos. Si se indica, también devuelve esos gastos.");
        return List.of(
            Map.of("name", GET_BALANCE,
                "description", "consultarBalance: total de ingresos, total de gastos y balance disponible "
                    + "(ingresos - gastos) del usuario, opcionalmente entre dos fechas.",
                "parameters", Map.of("type", "object", "properties", Map.of("from", from, "to", to))),
            Map.of("name", GET_EXPENSES_BY_CATEGORY,
                "description", "consultarGastosPorCategoria: gastos del usuario agrupados por categoría, de mayor "
                    + "a menor, opcionalmente entre dos fechas y filtrando una categoría.",
                "parameters", Map.of("type", "object",
                    "properties", Map.of("from", from, "to", to, "category", category))));
    }

    /** Runs a tool for the given user. Unknown tools or bad arguments return an "error" entry, never throw. */
    @Transactional(readOnly = true)
    public Map<String, Object> execute(Long userId, String name, Map<String, Object> args) {
        Map<String, Object> safeArgs = args == null ? Map.of() : args;
        try {
            LocalDate from = date(safeArgs.get("from"));
            LocalDate to = date(safeArgs.get("to"));
            if (from != null && to != null && from.isAfter(to)) {
                return Map.of("error", "La fecha inicial es posterior a la final");
            }
            return switch (name) {
                case GET_BALANCE -> balance(userId, from, to);
                case GET_EXPENSES_BY_CATEGORY -> expensesByCategory(userId, from, to, safeArgs.get("category"));
                default -> Map.of("error", "Herramienta desconocida: " + name);
            };
        } catch (DateTimeParseException ex) {
            return Map.of("error", "Fecha inválida; usa el formato YYYY-MM-DD");
        }
    }

    private Map<String, Object> balance(Long userId, LocalDate from, LocalDate to) {
        BalanceSummary summary = dashboard.balance(userId, from, to);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalIncome", summary.totalIncome().toPlainString());
        result.put("totalExpense", summary.totalExpense().toPlainString());
        result.put("balance", summary.balance().toPlainString());
        result.put("from", from == null ? "sin límite" : from.toString());
        result.put("to", to == null ? "sin límite" : to.toString());
        return result;
    }

    private Map<String, Object> expensesByCategory(Long userId, LocalDate from, LocalDate to, Object categoryArg) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", dashboard.expensesByCategory(userId, from, to).stream()
            .map(c -> Map.of("category", c.category(), "total", c.total().toPlainString()))
            .toList());
        if (categoryArg instanceof String categoryName && !categoryName.isBlank()) {
            Optional<Category> category = findExpenseCategory(categoryName);
            if (category.isEmpty()) {
                result.put("error", "No existe la categoría de gasto " + categoryName);
            } else {
                result.put("category", category.get().getName());
                result.put("expenses", transactions
                    .findExpensesOfCategory(userId, category.get().getId(), from, to, PageRequest.of(0, MAX_EXPENSES))
                    .stream()
                    .map(t -> Map.of("description", t.getDescription(), "amount", t.getAmount().toPlainString(),
                        "date", t.getTransactionDate().toString()))
                    .toList());
            }
        }
        return result;
    }

    /** Matches ignoring case and accents: "alimentacion" finds "Alimentación". */
    private Optional<Category> findExpenseCategory(String name) {
        String wanted = normalize(name);
        return categories.findByTypeOrderByIdAsc(TransactionType.EXPENSE).stream()
            .filter(c -> normalize(c.getName()).equals(wanted))
            .findFirst();
    }

    static String normalize(String text) {
        return Normalizer.normalize(text.strip().toLowerCase(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    private static LocalDate date(Object value) {
        return value instanceof String text && !text.isBlank() ? LocalDate.parse(text.strip()) : null;
    }
}
