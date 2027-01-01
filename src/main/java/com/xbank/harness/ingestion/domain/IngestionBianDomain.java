package com.xbank.harness.ingestion.domain;

import com.xbank.harness.data.domain.BianServiceDomain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typed BIAN Service Domain classifier replacing raw substring matching in {@code IngestionService}
 * (EAF-US-007 / XBF-9).
 *
 * <p>Uses compiled word-boundary token patterns so accidental substrings (e.g. {@code discard},
 * {@code placard}, {@code unaccountable}, {@code consenting}) never misclassify, and fails closed
 * when a single atomic PRD ambiguously spans multiple distinct BIAN Service Domains.</p>
 */
public enum IngestionBianDomain {

    CONSUMER_ACCOUNT(
            "Consumer Account",
            "ConsumerAccountFacility",
            "retail-accounts",
            false,
            BianServiceDomain.CURRENT_ACCOUNT,
            List.of(
                    "\\bconsumer\\s+account\\b",
                    "\\baccount\\s+balances?\\b",
                    "\\bbalance\\s+inquir(?:y|ies)\\b"
            )
    ),
    CURRENT_ACCOUNT(
            "Current Account",
            "CurrentAccountFacility",
            "core-deposits",
            false,
            BianServiceDomain.CURRENT_ACCOUNT,
            List.of(
                    "\\bcurrent\\s+accounts?\\b",
                    "\\bdemand\\s+deposit\\s+accounts?\\b"
            )
    ),
    CARD_AUTHORIZATION(
            "Card Authorization",
            "CardTransactionAuthorization",
            "cde-card-authorization",
            true,
            BianServiceDomain.CARD_AUTHORIZATION,
            List.of(
                    "\\bcard\\s+authorizations?\\b",
                    "\\bcard\\s+auth\\b",
                    "\\bpan\\s+authorizations?\\b"
            )
    ),
    OPEN_FINANCE_CONSENT(
            "Open Finance Consent",
            "CustomerAccessConsent",
            "open-finance-consent",
            false,
            BianServiceDomain.OPEN_FINANCE_CONSENT,
            List.of(
                    "\\bopen\\s+finance\\s+consents?\\b",
                    "\\bfapi2\\s+consents?\\b",
                    "\\b(?:aisp|pisp)\\s+consents?\\b",
                    "\\bcustomer\\s+access\\s+consents?\\b",
                    "\\bconsent\\s+(?:grant|revocation|lifecycle|mandate)\\b"
            )
    ),
    PAYMENT_EXECUTION(
            "Payment Execution",
            "PaymentExecutionProcedure",
            "payments-execution",
            false,
            BianServiceDomain.CURRENT_ACCOUNT,
            List.of(
                    "\\bpayment\\s+execution\\b",
                    "\\bpayment\\s+initiation\\b"
            )
    ),
    PARTY_ROUTING_PROFILE(
            "Party Routing",
            "PartyStateProfile",
            "party-routing",
            false,
            BianServiceDomain.ENTERPRISE_ARCHITECTURE,
            List.of(
                    "\\bparty\\s+routing(?:\\s+profile)?\\b"
            )
    ),
    CUSTOMER_OFFER(
            "Customer Offer",
            "CustomerOfferProcedure",
            "customer-offer",
            false,
            BianServiceDomain.ENTERPRISE_ARCHITECTURE,
            List.of(
                    "\\bcustomer\\s+offers?\\b"
            )
    );

    private final String canonicalName;
    private final String controlRecord;
    private final String boundedContext;
    private final boolean cdeScoped;
    private final BianServiceDomain alignedDataDomain;
    private final List<Pattern> tokenPatterns;

    IngestionBianDomain(
            String canonicalName,
            String controlRecord,
            String boundedContext,
            boolean cdeScoped,
            BianServiceDomain alignedDataDomain,
            List<String> regexPatterns
    ) {
        this.canonicalName = canonicalName;
        this.controlRecord = controlRecord;
        this.boundedContext = boundedContext;
        this.cdeScoped = cdeScoped;
        this.alignedDataDomain = alignedDataDomain;
        this.tokenPatterns = regexPatterns.stream()
                .map(rx -> Pattern.compile(rx, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE))
                .toList();
    }

    public String canonicalName() {
        return canonicalName;
    }

    public String controlRecord() {
        return controlRecord;
    }

    public String boundedContext() {
        return boundedContext;
    }

    public boolean cdeScoped() {
        return cdeScoped;
    }

    public BianServiceDomain alignedDataDomain() {
        return alignedDataDomain;
    }

    /**
     * Evaluates {@code prdContent} against all typed BIAN Service Domain token rules.
     * Fails closed if {@code prdContent} is blank, matches zero BIAN domains, or ambiguously
     * spans more than one BIAN Service Domain.
     */
    public static BianClassificationResult classify(String prdContent) {
        if (prdContent == null || prdContent.isBlank()) {
            throw new IllegalArgumentException("COMPLIANCE VIOLATION: PRD content cannot be empty.");
        }
        List<BianClassificationResult> matches = new ArrayList<>();
        for (IngestionBianDomain candidate : values()) {
            String indicator = candidate.firstMatch(prdContent);
            if (indicator != null) {
                matches.add(new BianClassificationResult(
                        candidate,
                        candidate.alignedDataDomain,
                        candidate.canonicalName,
                        candidate.controlRecord,
                        candidate.boundedContext,
                        candidate.cdeScoped,
                        indicator
                ));
            }
        }
        if (matches.isEmpty()) {
            throw new IllegalArgumentException(
                    "COMPLIANCE VIOLATION: PRD does not map to any standard BIAN Service Domain 100% accurately."
            );
        }
        if (matches.size() > 1) {
            List<String> conflicted = matches.stream()
                    .map(BianClassificationResult::canonicalDomainName)
                    .toList();
            throw new IllegalArgumentException(
                    "COMPLIANCE VIOLATION: Ambiguous multi-domain PRD spans multiple BIAN Service Domains: "
                            + String.join(", ", conflicted)
            );
        }
        return matches.getFirst();
    }

    private String firstMatch(String text) {
        for (Pattern pattern : tokenPatterns) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                return matcher.group();
            }
        }
        return null;
    }
}
