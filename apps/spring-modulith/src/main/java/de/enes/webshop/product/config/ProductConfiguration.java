package de.enes.webshop.product.config;

import de.enes.webshop.product.port.ProductRepository;
import de.enes.webshop.product.port.ReservationRepository;
import de.enes.webshop.product.port.StockRepository;
import de.enes.webshop.product.service.ProductService;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.interceptor.DefaultTransactionAttribute;
import org.springframework.transaction.interceptor.NameMatchTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

/**
 * Wires the framework-free product service with the Spring adapters behind its ports.
 *
 * <p>{@code reserve} and {@code release} each need one transaction, so that the stock locked by
 * {@link StockRepository#lockAll} stays locked until it is stored. The domain must not carry
 * {@code @Transactional}, so the transactions are added here with a proxy.
 */
@Configuration
class ProductConfiguration {

    @Bean
    ProductService productService(final ProductRepository products, final StockRepository stock,
                                  final ReservationRepository reservations,
                                  final PlatformTransactionManager transactionManager) {
        NameMatchTransactionAttributeSource transactional = new NameMatchTransactionAttributeSource();
        transactional.addTransactionalMethod("reserve", new DefaultTransactionAttribute());
        transactional.addTransactionalMethod("release", new DefaultTransactionAttribute());

        ProxyFactory proxy = new ProxyFactory(new ProductService(products, stock, reservations));
        proxy.setProxyTargetClass(true);
        proxy.addAdvice(new TransactionInterceptor(transactionManager, transactional));
        return (ProductService) proxy.getProxy();
    }
}
