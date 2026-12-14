package cl.milsabores.api.service;

import cl.milsabores.api.dto.ApiDtos.CreateOrderRequest;
import cl.milsabores.api.exception.ApiException;
import cl.milsabores.api.model.Product;
import cl.milsabores.api.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
public class PaymentAmountService {

    private final ProductRepository products;

    public PaymentAmountService(ProductRepository products) {
        this.products = products;
    }

    @Transactional(readOnly = true)
    public long calculate(CreateOrderRequest request) {

        BigDecimal total = BigDecimal.ZERO;
        Map<Long, Long> quantities = new HashMap<>();

        for (var item : request.items()) {
            if (item.quantity() < 1) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cantidad invalida."
                );
            }

            quantities.merge(
                item.productId(),
                (long) item.quantity(),
                Long::sum
            );
        }

        for (var entry : quantities.entrySet()) {

            Product product = products.findById(entry.getKey())
                .orElseThrow(() -> new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Producto no encontrado."
                ));

            if (!product.isActive()) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Producto no disponible."
                );
            }

            if (product.getStock() < entry.getValue()) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Stock insuficiente para " + product.getName()
                );
            }

            total = total.add(
                product.getFinalPrice().multiply(
                    BigDecimal.valueOf(entry.getValue())
                )
            );
        }

        if (total.signum() <= 0) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Monto de pago invalido."
            );
        }

        try {
            return total.longValueExact();
        } catch (ArithmeticException ex) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "El total debe expresarse en pesos enteros."
            );
        }
    }
}
