package com.example.stock.service;

import com.example.stock.model.Bill;
import com.example.stock.model.Customer;
import com.example.stock.model.Product;
import com.example.stock.model.ThreshHoldDTO;
import com.example.stock.repository.BillRepo;
import com.example.stock.repository.CustomerRepo;
import com.example.stock.repository.ProductRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileWriter;
import java.util.List;

@Service
public class StockService {
    @Autowired
    BillRepo billRepo;

    @Autowired
    CustomerRepo customerRepo;

    @Autowired
    ProductRepo productRepo;

    @Autowired
    WhatsAppSenderService whatsAppSenderService;

    @Autowired
    EmailService emailService;

    public Product addProduct(Product product) {
        return productRepo.save(product);
    }

    public Product updateStock(Product p, int id) {
        Product existing = productRepo.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
        existing.setpName(p.getpName());
        existing.setPrice(p.getPrice());
        existing.setGst(p.getGst());
        existing.setThreshold(p.getThreshold());

        existing.setStock(existing.getStock() + p.getStock());

        return productRepo.save(existing);
    }

    public Customer addCustomer(Customer c) {
        return customerRepo.save(c);
    }

    public ThreshHoldDTO placeOrder(int customerId, int productId, int quantity) {
        Customer customer = customerRepo.findById(customerId).orElseThrow(() -> new RuntimeException("Customer not found"));
        Product product = productRepo.findById(productId).orElseThrow(() -> new RuntimeException("Product not found"));

        if (product.getStock() < quantity) {
            throw new RuntimeException("Not enough stock!");
        }

        boolean paymentSuccess = Math.random() < 0.8;

        Bill bill = new Bill();
        bill.setCustomerId(customer.getcId());
        bill.setCustomerName(customer.getcName());
        bill.setMobileNo(customer.getMobile());
        bill.setProductId(product.getpId());
        bill.setProductName(product.getpName());
        bill.setQuantity(quantity);
        bill.setProductPrice(product.getPrice());
        bill.setGst(product.getGst());

        int gstAmount = (product.getPrice() * product.getGst()) / 100;
        int total = (product.getPrice() + gstAmount) * quantity;
        bill.setTotalAmount(total);

        if (!paymentSuccess) {
            bill.setPaymentStatus("FAILED");
            bill.setOrderStatus("ORDER_CANCELLED");
            billRepo.save(bill);

            //failed msg
            whatsAppSenderService.sendWhatsAppMs(
                    "+91" + customer.getMobile(),
                    "❌ Payment Failed!\nYour order for " + product.getpName() + " has been cancelled.");

            ThreshHoldDTO dto = new ThreshHoldDTO();
            dto.setBill(bill);
            dto.setAlertMessage(null);
            return dto;
        }

        product.setStock(product.getStock() - quantity);
        productRepo.save(product);


        bill.setPaymentStatus("SUCCESS");
        bill.setOrderStatus("ORDER_PLACED");
        billRepo.save(bill);

        String billMessage =
                "🧾 *Order Bill*\n\n" +
                        "Customer: " + customer.getcName() + "\n" +
                        "Product: " + product.getpName() + "\n" +
                        "Price: ₹" + product.getPrice() + "\n" +
                        "GST: " + product.getGst() + "%\n" +
                        "Quantity: " + quantity + "\n" +
                        "------------------------\n" +
                        "Total: *₹" + total + "*\n\n" +
                        "Status: ✔ Payment Successful";

        whatsAppSenderService.sendWhatsAppMs(
                "+91" + customer.getMobile(),
                "body" + billMessage
        );


        String alert = null;
        if (product.getStock() < product.getThreshold()) {
            alert = product.getpName() + " stock is below threshold! Please restock soon.";
            whatsAppSenderService.sendAdminAlert(alert);
        }

        ThreshHoldDTO dto = new ThreshHoldDTO();
        dto.setBill(bill);
        dto.setAlertMessage(alert);

        return dto;
    }

    public File generateStockCSV() {
        try {
            // Windows-safe temp directory
            String path = System.getProperty("java.io.tmpdir") + File.separator + "stock_report.csv";
            File file = new File(path);

            List<Product> list = productRepo.findAll();

            FileWriter writer = new FileWriter(file);
            writer.write("Product ID,Name,Price,GST,Stock,Threshold\n");

            for (Product p : list) {
                writer.write(
                        p.getpId() + "," +
                                p.getpName() + "," +
                                p.getPrice() + "," +
                                p.getGst() + "," +
                                p.getStock() + "," +
                                p.getThreshold() + "\n"
                );
            }

            writer.close();

            emailService.sendStockReport(file);

            return file;

        } catch (Exception e) {
            throw new RuntimeException("Failed to create/send CSV: " + e.getMessage());
        }
    }
}