package demo;

import java.io.IOException;
import java.math.RoundingMode;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

/** Writes money as text, e.g. "12.50 INR". Jackson 3: JsonSerializer becomes ValueSerializer. */
class MoneySerializer extends JsonSerializer<Money> {

    @Override
    public void serialize(Money value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        gen.writeString(value.amount().setScale(2, RoundingMode.HALF_UP).toPlainString() + " " + value.currency());
    }
}
