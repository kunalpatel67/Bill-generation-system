package com.example.stock.controller;

import com.example.stock.model.Customer;
import com.example.stock.model.Product;
import com.example.stock.model.ThreshHoldDTO;
import com.example.stock.service.EmailService;
import com.example.stock.service.StockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("stock")
public class StockController {
    @Autowired
    StockService stockService;

    @Autowired
    EmailService emailService;

    @PostMapping("addProduct")
    public Product addProduct(@RequestBody Product product) {
        return stockService.addProduct(product);
    }

    @PutMapping("updateStock/{id}")
    public Product updateStock(@RequestBody Product p, @PathVariable int id) {
        return stockService.updateStock(p,id);
    }

    @PostMapping("add-customer")
    public Customer addCustomer(@RequestBody Customer c){
        return stockService.addCustomer(c);
    }

    @PostMapping("placeOrder/{customerId}/{productId}/{quantity}")
    public ThreshHoldDTO placeOrder(
            @PathVariable int customerId,
            @PathVariable int productId,
            @PathVariable int quantity)
    {
        return stockService.placeOrder(customerId,productId,quantity);
    }

    @GetMapping("sendStockReport")
    public String sendStockReport() throws Exception {
        stockService.generateStockCSV();
        return "Stock report sent to admin email!";
    }
}
