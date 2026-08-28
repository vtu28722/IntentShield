package com.intentshield.service;

import com.intentshield.model.Constraint;
import com.intentshield.model.Intent;
import com.intentshield.model.User;
import com.intentshield.repository.ConstraintRepository;
import com.intentshield.repository.IntentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IntentService {
    private final IntentRepository intentRepository;
    private final ConstraintRepository constraintRepository;

    public IntentService(IntentRepository intentRepository, ConstraintRepository constraintRepository) {
        this.intentRepository = intentRepository;
        this.constraintRepository = constraintRepository;
    }

    @Transactional
    public Intent createIntent(User user, String rawText) {
        Intent intent = new Intent(user, rawText);
        intent = intentRepository.save(intent);

        BigDecimal limitAmount = parseLimit(rawText);
        String allowedBrands = parseAllowedBrands(rawText);
        String allowedCategories = parseAllowedCategories(rawText);
        LocalDateTime expiryDate = parseExpiry(rawText);

        Constraint constraint = new Constraint(intent, limitAmount, allowedBrands, allowedCategories, expiryDate);
        constraintRepository.save(constraint);

        return intent;
    }

    private BigDecimal parseLimit(String text) {
        Pattern pattern = Pattern.compile("(?i)(?:\\$|USD|INR|Rs\\.?)\\s*([0-9]+(?:\\.[0-9]+)?)");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return new BigDecimal(matcher.group(1));
        }
        Pattern numberPattern = Pattern.compile("\\b([0-9]+(?:\\.[0-9]+)?)\\b");
        Matcher numMatcher = numberPattern.matcher(text);
        if (numMatcher.find()) {
            return new BigDecimal(numMatcher.group(1));
        }
        return new BigDecimal("100.00");
    }

    private String parseAllowedBrands(String text) {
        if (text.toLowerCase().contains("logi")) {
            return "Logi";
        }
        Pattern pattern = Pattern.compile("(?i)brand[s]?\\s*(?:like|of|is|:)?\\s*([A-Za-z0-9]+)");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "Any";
    }

    private String parseAllowedCategories(String text) {
        Pattern pattern = Pattern.compile("(?i)categor(?:y|ies)\\s*(?:like|of|is|:)?\\s*([A-Za-z0-9]+)");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1);
        }
        if (text.toLowerCase().contains("electronics")) {
            return "Electronics";
        }
        if (text.toLowerCase().contains("software")) {
            return "Software";
        }
        if (text.toLowerCase().contains("office")) {
            return "Office";
        }
        return "Any";
    }

    private LocalDateTime parseExpiry(String text) {
        Pattern pattern = Pattern.compile("(?i)(\\d+)\\s*day[s]?");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            int days = Integer.parseInt(matcher.group(1));
            return LocalDateTime.now().plusDays(days);
        }
        return LocalDateTime.now().plusDays(30);
    }
}
