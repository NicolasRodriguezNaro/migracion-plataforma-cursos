package proyectasaber.repository.jpa;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import proyectasaber.domain.SecretosUtil;

/**
 * Conversor de secretos cifrados con SecretosUtil (enc:v1:...). Vacio se
 * guarda como NULL y NULL se lee como cadena vacia, igual que hacian los DAOS.
 */
@Converter
public class SecretoCifradoConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.trim().isEmpty()) return null;
        return SecretosUtil.cifrar(attribute.trim());
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty()) return "";
        return SecretosUtil.descifrar(dbData);
    }
}
