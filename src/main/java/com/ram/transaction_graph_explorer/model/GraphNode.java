package com.ram.transaction_graph_explorer.model;

import java.util.ArrayList;
import java.util.List;

public class GraphNode {

    private String id;
    private String parentId;
    private String name;
    private String accountNumber;
    private List<NodeTransaction> transactions = new ArrayList<>();

    public GraphNode() {
    }

    public GraphNode(
            String id,
            String parentId,
            String name,
            String accountNumber,
            List<NodeTransaction> transactions) {

        this.id = id;
        this.parentId = parentId;
        this.name = name;
        this.accountNumber = accountNumber;
        this.transactions = transactions;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public List<NodeTransaction> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<NodeTransaction> transactions) {
        this.transactions = transactions;
    }
}