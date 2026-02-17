package pl.thinkdata;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/elibri")
public class ElibriController {

    private final ElibriService elibriService;

    public ElibriController(ElibriService elibriService) {
        this.elibriService = elibriService;
    }

    /**
     * GET /api/elibri/products/{recordReference}
     * Przykład: GET /api/elibri/products/91adec74ce091edadaab
     */
    @GetMapping("/products/{recordReference}")
    public ResponseEntity<ApiResponse<Product>> getProduct(@PathVariable String recordReference) {
        Product product = elibriService.getProduct(recordReference);
        return ResponseEntity.ok(ApiResponse.ok(product));
    }

    /**
     * GET /api/elibri/queues
     */
    @GetMapping("/queues")
    public ResponseEntity<ApiResponse<List<QueueStatus>>> getQueues() {
        List<QueueStatus> queues = elibriService.getQueues();
        return ResponseEntity.ok(ApiResponse.ok(queues));
    }

    /**
     * POST /api/elibri/queues/{queueName}/pop?count=5&testing=true&offset=0
     */
    @PostMapping("/queues/{queueName}/pop")
    public ResponseEntity<ApiResponse<PopResult>> popQueue(
            @PathVariable String queueName,
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "true") boolean testing,
            @RequestParam(required = false) Integer offset) {

        PopResult result = elibriService.popQueue(queueName, count, testing, offset);

        String msg = result.getProductsCount() == 0
                ? "Kolejka '" + queueName + "' jest pusta"
                : "Pobrano " + result.getProducts().size() + " produkt(ów) z kolejki '" + queueName + "'";

        return ResponseEntity.ok(ApiResponse.ok(result, msg));
    }

    /**
     * GET /api/elibri/queues/{queueName}/last-pop
     */
    @GetMapping("/queues/{queueName}/last-pop")
    public ResponseEntity<ApiResponse<PopResult>> getLastPop(@PathVariable String queueName) {
        PopResult result = elibriService.getLastPop(queueName);
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    /**
     * POST /api/elibri/queues/refill
     */
    @PostMapping("/queues/refill")
    public ResponseEntity<ApiResponse<Void>> refillAll() {
        elibriService.refillAll();
        return ResponseEntity.ok(ApiResponse.ok(null, "Kolejki zostały wypełnione"));
    }
}