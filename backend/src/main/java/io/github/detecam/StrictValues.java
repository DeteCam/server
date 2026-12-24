package io.github.detecam;

import org.springframework.boot.jackson.JacksonComponent;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;

/** JSON으로는 읽히지만 DB나 화면이 다룰 수 없는 값을 받을 때 거절한다. */
@JacksonComponent
class StrictValues {
    /** 1e999는 무한대가 되고 "NaN"은 숫자가 아니다. 저장하면 웹 화면과 앱이 그 점검을 읽지 못한다. */
    static class FiniteNumber extends StdScalarDeserializer<Double> {
        FiniteNumber() {
            super(Double.class);
        }

        @Override
        public Double deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.currentToken().isNumeric()) {
                return (Double) context.handleUnexpectedToken(Double.class, parser);
            }
            double value = parser.getDoubleValue();
            if (!Double.isFinite(value)) {
                throw context.weirdNumberException(value, Double.class, "무한대");
            }
            return value;
        }
    }

    /** PostgreSQL의 글에는 0번 글자(NUL)를 넣을 수 없다. */
    static class Text extends StdScalarDeserializer<String> {
        Text() {
            super(String.class);
        }

        @Override
        public String deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                return (String) context.handleUnexpectedToken(String.class, parser);
            }
            String value = parser.getString();
            if (value.indexOf('\0') >= 0) {
                throw context.weirdStringException(value, String.class, "0번 글자");
            }
            return value;
        }
    }
}
