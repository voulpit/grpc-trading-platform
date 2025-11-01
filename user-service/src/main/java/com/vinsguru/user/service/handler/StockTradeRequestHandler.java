package com.vinsguru.user.service.handler;

import com.vinsguru.common.Ticker;
import com.vinsguru.user.StockTradeRequest;
import com.vinsguru.user.StockTradeResponse;
import com.vinsguru.user.entity.PortfolioItem;
import com.vinsguru.user.entity.User;
import com.vinsguru.user.exceptions.InsufficientBalanceException;
import com.vinsguru.user.exceptions.InsufficientSharesException;
import com.vinsguru.user.exceptions.UnknownTickerException;
import com.vinsguru.user.exceptions.UnknownUserException;
import com.vinsguru.user.repository.PortfolioItemRepository;
import com.vinsguru.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class StockTradeRequestHandler {
    private final UserRepository userRepository;
    private final PortfolioItemRepository portfolioItemRepository;

    public StockTradeRequestHandler(UserRepository userRepository, PortfolioItemRepository portfolioItemRepository) {
        this.userRepository = userRepository;
        this.portfolioItemRepository = portfolioItemRepository;
    }

    @Transactional // for the tables
    public StockTradeResponse buyStock(StockTradeRequest request) {
        // validate
        this.validateTicker(request.getTicker());
        User user = this.userRepository
                .findById(request.getUserId())
                .orElseThrow(() -> new UnknownUserException(request.getUserId()));
        var totalPrice = request.getQuantity() * request.getPrice();
        this.validateUserBalance(user.getId(), user.getBalance(), totalPrice);

        // update tables
        user.setBalance(user.getBalance() - totalPrice);
        portfolioItemRepository.findAllByUserIdAndTicker(request.getUserId(), request.getTicker())
                .ifPresentOrElse(
                        item -> item.setQuantity(item.getQuantity() + request.getQuantity()), // if present: update portfolio
                        () -> this.portfolioItemRepository.save(newPortfolioItem(request))); // else: insert

        // build response
        StockTradeResponse response = StockTradeResponse.newBuilder()
                .setAction(request.getAction())
                .setUserId(request.getUserId())
                .setBalance(user.getBalance())
                .setPrice(request.getPrice())
                .setTicker(request.getTicker())
                .setQuantity(request.getQuantity())
                .setTotalPrice(totalPrice)
                .build();
        return response;
    }

    @Transactional // for the tables
    public StockTradeResponse sellStock(StockTradeRequest request) {
        // validate
        this.validateTicker(request.getTicker());
        User user = this.userRepository
                .findById(request.getUserId())
                .orElseThrow(() -> new UnknownUserException(request.getUserId()));
        PortfolioItem portfolioItem = this.portfolioItemRepository.findAllByUserIdAndTicker(user.getId(), request.getTicker())
                .filter(item -> item.getQuantity() >= request.getQuantity())
                .orElseThrow(() -> new InsufficientSharesException(user.getId()));

        // update tables
        var totalPrice = request.getQuantity() * request.getPrice();
        user.setBalance(user.getBalance() + totalPrice);
        portfolioItem.setQuantity(portfolioItem.getQuantity() - request.getQuantity());

        // build response
        StockTradeResponse response = StockTradeResponse.newBuilder()
                .setAction(request.getAction())
                .setUserId(request.getUserId())
                .setBalance(user.getBalance())
                .setPrice(request.getPrice())
                .setTicker(request.getTicker())
                .setQuantity(request.getQuantity())
                .setTotalPrice(totalPrice)
                .build();
        return response;
    }

    private void validateTicker(Ticker ticker) {
        if (Ticker.UNKNOWN.equals(ticker)) {
            throw new UnknownTickerException();
        }
    }

    private void validateUserBalance(Integer userId, Integer userBalance, Integer totalPrice) {
        if (totalPrice > userBalance) {
            throw new InsufficientBalanceException(userId);
        }
    }

    private PortfolioItem newPortfolioItem(StockTradeRequest request) {
        PortfolioItem portfolioItem = new PortfolioItem();
        portfolioItem.setUserId(request.getUserId());
        portfolioItem.setQuantity(request.getQuantity());
        portfolioItem.setTicker(request.getTicker());
        return portfolioItem;
    }
}
