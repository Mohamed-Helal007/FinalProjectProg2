package com.hospital.billing;

import java.math.BigDecimal;
import java.util.Objects;

public final class InvoiceLineItem {
    private final String itemId;
    private final String description;
    private final int quantity;
    private final BigDecimal unitPrice;

    public InvoiceLineItem(String itemId, String description, int quantity, BigDecimal unitPrice) {
        this.itemId = itemId;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public static InvoiceLineItem from(BillableItem item) {
        return new InvoiceLineItem(item.getItemId(), item.getDescription(), item.getQuantity(), item.getUnitPrice());
    }

    public String getItemId() {
        return itemId;
    }

    public String getDescription() {
        return description;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public String serialize() {
        return clean(itemId) + "~" + clean(description) + "~" + quantity + "~" + unitPrice;
    }

    public static InvoiceLineItem deserialize(String value) {
        String[] parts = value.split("~", -1);
        return new InvoiceLineItem(parts[0], parts[1], Integer.parseInt(parts[2]), new BigDecimal(parts[3]));
    }

    private static String clean(String value) {
        return Objects.toString(value, "").replace("~", " ").replace(";", " ").replace("|", " ");
    }
}
