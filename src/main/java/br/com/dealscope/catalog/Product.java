package br.com.dealscope.catalog;
import jakarta.persistence.*;
import java.util.*;
@Entity @Table(name="products")
public class Product {
    @Id public UUID id = UUID.randomUUID();
    @Column(nullable=false,length=200) public String name;
    @Column(nullable=false,length=100) public String brand;
    @Column(nullable=false,length=120) public String model;
    @Column(nullable=false,length=100) public String category;
    @Column(nullable=false,length=120) public String variant;
    @Column(name="identity_key",nullable=false,unique=true,length=400) public String identityKey;
    @Column(length=1000) public String imageUrl;
    @ElementCollection @CollectionTable(name="product_specs",joinColumns=@JoinColumn(name="product_id"))
    @MapKeyColumn(name="spec_key",length=80) @Column(name="spec_value",length=200,nullable=false)
    public Map<String,String> specifications = new HashMap<>();
    public UUID getId() { return id; }
    protected Product() {}
}
