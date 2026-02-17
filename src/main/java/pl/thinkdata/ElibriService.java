package pl.thinkdata;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.thinkdata.ElibriHttpClient.RawResponse;

import java.util.List;

@Service
public class ElibriService {

    private final ElibriHttpClient http;
    private final OnixParser parser;

    public ElibriService(ElibriHttpClient http, OnixParser parser) {
        this.http = http;
        this.parser = parser;
    }

    public Product getProduct(String recordReference) {
        try {
            RawResponse raw = http.get("/products/" + recordReference);
            handleErrors(raw, "Produkt [" + recordReference + "]");
            List<Product> products = parser.parseProducts(raw.body());
            if (products.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Nie znaleziono produktu w odpowiedzi ONIX");
            }
            return products.get(0);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Błąd pobierania produktu: " + e.getMessage(), e);
        }
    }

    public List<QueueStatus> getQueues() {
        try {
            RawResponse raw = http.get("/queues");
            handleErrors(raw, "Kolejki");
            return parser.parseQueues(raw.body());
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Błąd pobierania kolejek: " + e.getMessage(), e);
        }
    }

    public PopResult popQueue(String queueName, int count, boolean testing, Integer offset) {
        try {
            String body = "count=" + clamp(count, 1, 30)
                    + "&testing=" + (testing ? "1" : "0")
                    + (testing && offset != null ? "&offset=" + offset : "");
            RawResponse raw = http.post("/queues/" + queueName + "/pop", body);
            handleErrors(raw, "POP/" + queueName);
            int productsCount = raw.popProductsCount();
            List<Product> products = raw.isEmpty() ? List.of() : parser.parseProducts(raw.body());
            return new PopResult(queueName, productsCount, testing, products);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Błąd POP kolejki: " + e.getMessage(), e);
        }
    }

    public void refillAll() {
        try {
            RawResponse raw = http.post("/queues/refill_all", "");
            handleErrors(raw, "refill_all");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Błąd refill_all: " + e.getMessage(), e);
        }
    }

    public PopResult getLastPop(String queueName) {
        try {
            RawResponse raw = http.get("/queues/" + queueName + "/last_pop");
            handleErrors(raw, "last_pop/" + queueName);
            List<Product> products = raw.isEmpty() ? List.of() : parser.parseProducts(raw.body());
            return new PopResult(queueName, products.size(), false, products);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Błąd last_pop: " + e.getMessage(), e);
        }
    }

    private void handleErrors(RawResponse raw, String context) {
        switch (raw.status()) {
            case 200 -> { /* ok */ }
            case 401 -> throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Błędne dane logowania Elibri");
            case 403 -> throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    context + ": brak dostępu");
            case 404 -> throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    context + ": nie znaleziono");
            case 412 -> throw new ResponseStatusException(HttpStatus.PRECONDITION_FAILED,
                    context + ": brak wcześniejszego pobrania");
            case 429 -> throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Przekroczono dzienny limit zapytań Elibri");
            default -> {
                if (!raw.isSuccess()) {
                    throw new ResponseStatusException(
                            HttpStatus.valueOf(raw.status()),
                            context + ": nieoczekiwany błąd HTTP " + raw.status());
                }
            }
        }
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}