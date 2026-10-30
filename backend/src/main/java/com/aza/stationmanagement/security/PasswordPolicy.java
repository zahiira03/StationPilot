package com.aza.stationmanagement.security;
import com.aza.stationmanagement.exception.BusinessRuleException;
public final class PasswordPolicy {
 private PasswordPolicy() {}
 public static void validate(String password) {
  if(password==null || password.length()<8 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72
   || password.chars().anyMatch(Character::isWhitespace) || !password.matches(".*[A-Z].*")
   || !password.matches(".*[a-z].*") || !password.matches(".*[0-9].*") || !password.matches(".*[^a-zA-Z0-9].*"))
   throw new BusinessRuleException("Le mot de passe doit contenir au moins 8 caractères, une majuscule, une minuscule, un chiffre et un caractère spécial, sans espace (72 octets maximum).");
 }
}
