package pl.thinkdata;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class QueueStatus {
    private String name;
    private int productsCount;
    private String lastInsertAt;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getProductsCount() { return productsCount; }
    public void setProductsCount(int productsCount) { this.productsCount = productsCount; }
    public String getLastInsertAt() { return lastInsertAt; }
    public void setLastInsertAt(String lastInsertAt) { this.lastInsertAt = lastInsertAt; }
}