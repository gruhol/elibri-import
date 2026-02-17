package pl.thinkdata;

import org.springframework.stereotype.Component;
import org.w3c.dom.*;

import javax.xml.parsers.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class OnixParser {

    public List<Product> parseProducts(String xml) throws Exception {
        if (xml == null || xml.isBlank()) return List.of();

        Document doc = parseXml(xml);
        NodeList productNodes = doc.getElementsByTagNameNS("*", "Product");
        if (productNodes.getLength() == 0) {
            productNodes = doc.getElementsByTagName("Product");
        }

        List<Product> result = new ArrayList<>();
        for (int i = 0; i < productNodes.getLength(); i++) {
            result.add(mapProduct((Element) productNodes.item(i)));
        }
        return result;
    }

    public List<QueueStatus> parseQueues(String xml) throws Exception {
        if (xml == null || xml.isBlank()) return List.of();

        Document doc = parseXml(xml);
        NodeList nodes = doc.getElementsByTagName("queue");

        List<QueueStatus> result = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element el = (Element) nodes.item(i);
            QueueStatus qs = new QueueStatus();
            qs.setName(el.getAttribute("name"));
            qs.setLastInsertAt(el.getAttribute("last_insert_at"));
            String countStr = el.getAttribute("products_count");
            qs.setProductsCount(countStr.isBlank() ? 0 : Integer.parseInt(countStr));
            result.add(qs);
        }
        return result;
    }

    private Product mapProduct(Element el) {
        Product p = new Product();
        p.setRecordReference(text(el, "RecordReference"));
        p.setIsbn13(extractIsbn(el));
        p.setTitle(textNS(el, "TitleText"));
        p.setSubtitle(emptyToNull(textNS(el, "Subtitle")));
        p.setPublisherName(textNS(el, "PublisherName"));
        p.setPublishingDate(extractPublishingDate(el));
        p.setPublishingStatus(emptyToNull(text(el, "PublishingStatus")));
        p.setProductForm(emptyToNull(text(el, "ProductForm")));
        p.setDescription(emptyToNull(extractDescription(el)));
        p.setLanguage(emptyToNull(extractLanguage(el)));

        List<Product.Contributor> contributors = extractContributors(el);
        p.setContributors(contributors.isEmpty() ? null : contributors);

        List<Product.Price> prices = extractPrices(el);
        p.setPrices(prices.isEmpty() ? null : prices);

        return p;
    }

    private String extractIsbn(Element el) {
        NodeList ids = el.getElementsByTagNameNS("*", "ProductIdentifier");
        if (ids.getLength() == 0) ids = el.getElementsByTagName("ProductIdentifier");
        for (int i = 0; i < ids.getLength(); i++) {
            Element id = (Element) ids.item(i);
            String type = text(id, "ProductIDType");
            if ("15".equals(type) || "03".equals(type)) {
                return text(id, "IDValue");
            }
        }
        return null;
    }

    private List<Product.Contributor> extractContributors(Element el) {
        NodeList nodes = el.getElementsByTagNameNS("*", "Contributor");
        if (nodes.getLength() == 0) nodes = el.getElementsByTagName("Contributor");

        List<Product.Contributor> list = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element c = (Element) nodes.item(i);
            Product.Contributor contrib = new Product.Contributor();
            String name = text(c, "PersonName");
            if (name.isBlank()) {
                String first = text(c, "NamesBeforeKey");
                String last = text(c, "KeyNames");
                name = (first + " " + last).trim();
            }
            contrib.setName(name);
            String role = text(c, "ContributorRole");
            contrib.setRole(emptyToNull(role));
            contrib.setRoleDescription(emptyToNull(resolveRole(role)));
            if (!name.isBlank()) list.add(contrib);
        }
        return list;
    }

    private String extractPublishingDate(Element el) {
        NodeList nodes = el.getElementsByTagNameNS("*", "PublishingDate");
        if (nodes.getLength() == 0) nodes = el.getElementsByTagName("PublishingDate");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element d = (Element) nodes.item(i);
            String role = text(d, "PublishingDateRole");
            if ("01".equals(role) || role.isBlank()) {
                return emptyToNull(text(d, "Date"));
            }
        }
        return null;
    }

    private String extractDescription(Element el) {
        NodeList nodes = el.getElementsByTagNameNS("*", "TextContent");
        if (nodes.getLength() == 0) nodes = el.getElementsByTagName("TextContent");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element t = (Element) nodes.item(i);
            String type = text(t, "TextType");
            if ("03".equals(type) || "02".equals(type)) {
                return text(t, "Text").replaceAll("<[^>]+>", "").trim();
            }
        }
        return null;
    }

    private List<Product.Price> extractPrices(Element el) {
        NodeList nodes = el.getElementsByTagNameNS("*", "Price");
        if (nodes.getLength() == 0) nodes = el.getElementsByTagName("Price");

        List<Product.Price> list = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element pe = (Element) nodes.item(i);
            String amount = text(pe, "PriceAmount");
            if (amount.isBlank()) continue;
            Product.Price price = new Product.Price();
            price.setAmount(amount);
            price.setCurrency(emptyToNull(text(pe, "CurrencyCode")));
            price.setPriceType(emptyToNull(text(pe, "PriceType")));
            list.add(price);
        }
        return list;
    }

    private String extractLanguage(Element el) {
        NodeList nodes = el.getElementsByTagNameNS("*", "Language");
        if (nodes.getLength() == 0) nodes = el.getElementsByTagName("Language");
        if (nodes.getLength() > 0) {
            return emptyToNull(text((Element) nodes.item(0), "LanguageCode"));
        }
        return null;
    }

    private Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        try (InputStream is = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))) {
            Document doc = builder.parse(is);
            doc.getDocumentElement().normalize();
            return doc;
        }
    }

    private String text(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagName(tag);
        if (nodes.getLength() > 0) {
            String v = nodes.item(0).getTextContent();
            return v != null ? v.trim() : "";
        }
        return "";
    }

    private String textNS(Element parent, String tag) {
        NodeList nodes = parent.getElementsByTagNameNS("*", tag);
        if (nodes.getLength() > 0) {
            String v = nodes.item(0).getTextContent();
            return v != null ? v.trim() : "";
        }
        return text(parent, tag);
    }

    private String emptyToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    private String resolveRole(String code) {
        return switch (code == null ? "" : code) {
            case "A01" -> "Author";
            case "A02" -> "With";
            case "A03" -> "Screenwriter";
            case "A06" -> "Composer";
            case "A12" -> "Illustrator";
            case "B01" -> "Editor";
            case "B06" -> "Translated by";
            case "E07" -> "Read by";
            default -> null;
        };
    }
}