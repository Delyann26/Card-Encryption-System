package crypto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EncryptionService {

    private final int baseShift;
    private final Map<String, List<String>> cryptogramsByCard;
    private final Map<String, String> cardsByCryptogram;

    public EncryptionService(int baseShift) {
        if (baseShift <= 0) {
            throw new IllegalArgumentException("shift must be greater than 0");
        }
        this.baseShift = baseShift;
        cryptogramsByCard = new HashMap<>();
        cardsByCryptogram = new HashMap<>();
    }

    public synchronized Map<String, List<String>> getCryptogramsByCard() {
        Map<String, List<String>> copy = new HashMap<>();
        for (var e : cryptogramsByCard.entrySet()) {
            copy.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        return copy;
    }

    public synchronized Map<String, String> getCardsByCryptogram() {
       Map<String, String> copy = new HashMap<>();
       for (var e : cardsByCryptogram.entrySet()) {
           copy.put(e.getKey(), e.getValue());
       }
       return copy;
    }

    public synchronized String encrypt(String cardNumber) {
        String normalizedCardNumber = normalize(cardNumber);
        validateCardNumber(normalizedCardNumber);

        List<String> history = cryptogramsByCard.computeIfAbsent(normalizedCardNumber, k -> new ArrayList<>());
        int retriesSoFar = Math.max(0, history.size() - 1);

        if (retriesSoFar >= 12) {
            throw new IllegalStateException("More than 12 attempts to encrypt an already encrypted card!");
        }

        String cryptogram = makeCryptogram(normalizedCardNumber, history.size());
        history.add(cryptogram);
        cardsByCryptogram.put(cryptogram, normalizedCardNumber);

        return cryptogram;
    }

    public synchronized String decrypt(String cryptogram) {
        String normalizedCryptogram = normalize(cryptogram);
        if (normalizedCryptogram.length() != 16) {
            throw new IllegalArgumentException("The cryptogram's length is not equal to 16!");
        }
        if (!normalizedCryptogram.matches("^[0-9]{16}$")) {
            throw new IllegalArgumentException("The cryptogram's must contain digits only!");
        }
        if (!cardsByCryptogram.containsKey(normalizedCryptogram)) {
            throw new IllegalArgumentException("The cryptogram does not exist!");
        }
        return cardsByCryptogram.get(normalizedCryptogram);
    }

    private String makeCryptogram(String cardNumber, int historySize) {
        int chosenShift = (baseShift + historySize) % 16;
        int digitShift = chosenShift % 10;

        StringBuilder cipherText = new StringBuilder(cardNumber.length());
        for (int i = 0; i < cardNumber.length(); i++) {
            int digit = cardNumber.charAt(i) - '0';
            int encryptedDigit = (digit + digitShift) % 10;
            cipherText.append((char) ('0' + encryptedDigit));
        }

        return cipherText.toString();
    }

    private String normalize(String cardNumber) {
        if (cardNumber == null) {
            throw new NullPointerException("Card number cannot be null!");
        }
        return cardNumber.replaceAll("\\s+", "");
    }

    private void validateCardNumber(String cardNumber) {
        if (cardNumber.length() != 16) {
            throw new IllegalArgumentException("Invalid card length!");
        }
        if (!cardNumber.matches("^[3456][0-9]{15}$")) {
            throw new IllegalArgumentException("Card number must contain only digits and start with 3, 4, 5, or 6!");
        }
        if (!isLuhnValid(cardNumber)) {
            throw new IllegalArgumentException("Luhn validation failed!");
        }
    }

    private boolean isLuhnValid(String cardNumber) {
        int sum = 0;
        boolean alternate = false;

        for (int i = cardNumber.length() - 1; i >= 0; i--) {
            int digit = cardNumber.charAt(i) - '0';

            if (alternate) {
                digit *= 2;
                if (digit > 9) {
                    int first = digit / 10;
                    int second = digit % 10;
                    digit = first + second;
                }
            }

            sum += digit;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }
}
