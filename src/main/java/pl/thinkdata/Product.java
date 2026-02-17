package pl.thinkdata;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class Product {

    private String recordReference;
    private String isbn13;
    private String title;
    private String subtitle;
    private List<Contributor> contributors;
    private String publisherName;
    private String publishingDate;
    private String publishingStatus;
    private String productForm;
    private String description;
    private List<Price> prices;
    private String language;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Contributor {
        private String name;
        private String role;
        private String roleDescription;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getRoleDescription() { return roleDescription; }
        public void setRoleDescription(String v) { this.roleDescription = v; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Price {
        private String amount;
        private String currency;
        private String priceType;

        public String getAmount() { return amount; }
        public void setAmount(String amount) { this.amount = amount; }
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
        public String getPriceType() { return priceType; }
        public void setPriceType(String priceType) { this.priceType = priceType; }
    }

    public String getRecordReference() { return recordReference; }
    public void setRecordReference(String v) { this.recordReference = v; }
    public String getIsbn13() { return isbn13; }
    public void setIsbn13(String v) { this.isbn13 = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String v) { this.subtitle = v; }
    public List<Contributor> getContributors() { return contributors; }
    public void setContributors(List<Contributor> v) { this.contributors = v; }
    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String v) { this.publisherName = v; }
    public String getPublishingDate() { return publishingDate; }
    public void setPublishingDate(String v) { this.publishingDate = v; }
    public String getPublishingStatus() { return publishingStatus; }
    public void setPublishingStatus(String v) { this.publishingStatus = v; }
    public String getProductForm() { return productForm; }
    public void setProductForm(String v) { this.productForm = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public List<Price> getPrices() { return prices; }
    public void setPrices(List<Price> v) { this.prices = v; }
    public String getLanguage() { return language; }
    public void setLanguage(String v) { this.language = v; }
}