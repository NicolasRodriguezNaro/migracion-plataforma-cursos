package proyectasaber.repository.jpa;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import proyectasaber.domain.SecretosUtil;

/**
 * Convierte la API key de IA entre texto plano en memoria y el valor cifrado
 * (enc:v1:...) que se guarda en configuracion_sistema. Mismo comportamiento
 * que ConfiguracionSistemaDAO.cifrar/descifrar: vacio se guarda como NULL.
 */
@Converter
public class ApiKeyIAConverter implements AttributeConverter<String, String> {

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
