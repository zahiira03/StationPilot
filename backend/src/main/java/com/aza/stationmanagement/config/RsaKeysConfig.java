package com.aza.stationmanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;


@ConfigurationProperties(prefix="rsa") // va vers le fichier properties recupere les valeur qui sont dans fichier commence par rsa et injecte les
public record RsaKeysConfig(RSAPublicKey publicKey, RSAPrivateKey privateKey ) {



}
