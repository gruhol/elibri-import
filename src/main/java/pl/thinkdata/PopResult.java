package pl.thinkdata;

import java.util.List;

public class PopResult {

    private String queueName;
    private int productsCount;
    private boolean testingMode;
    private List<Product> products;

    public PopResult() {}

    public PopResult(String queueName, int productsCount, boolean testingMode, List<Product> products) {
        this.queueName = queueName;
        this.productsCount = productsCount;
        this.testingMode = testingMode;
        this.products = products;
    }

    public String getQueueName() { return queueName; }
    public void setQueueName(String v) { this.queueName = v; }
    public int getProductsCount() { return productsCount; }
    public void setProductsCount(int v) { this.productsCount = v; }
    public boolean isTestingMode() { return testingMode; }
    public void setTestingMode(boolean v) { this.testingMode = v; }
    public List<Product> getProducts() { return products; }
    public void setProducts(List<Product> v) { this.products = v; }
}