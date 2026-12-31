package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsonFormatVisitors.JsonFormatVisitorWrapper;
import com.fasterxml.jackson.databind.jsonFormatVisitors.JsonObjectFormatVisitor;
import com.fasterxml.jackson.databind.ser.DefaultSerializerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonNullableUnwrappedTest extends ModuleTestBase
{
    static class Child {
        public String name = "Bob";
    }

    static class JsonNullableParent {
        @JsonUnwrapped(prefix = "XX.")
        public JsonNullable<Child> child = JsonNullable.of(new Child());
    }

    static class Envelope {
        public String id = "foo";

        @JsonUnwrapped(prefix = "outer.", suffix = ".end")
        public JsonNullable<JsonNullableParent> parent = JsonNullable.of(new JsonNullableParent());
    }

    static class Dynamic {
        @JsonUnwrapped(prefix = "child.")
        public JsonNullable<Object> value;
    }

    static class Counts {
        @JsonUnwrapped
        public JsonNullable<Map<String, Integer>> counts = JsonNullable.of(Map.of("one", 1));
    }

    static class Scalar {
        @JsonUnwrapped
        public JsonNullable<String> value = JsonNullable.undefined();
    }

    static class DisabledUnwrapping {
        @JsonUnwrapped(enabled = false)
        public JsonNullable<Child> child = JsonNullable.of(new Child());
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void unwrapsPresentValueWithPrefix(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        assertEquals(aposToQuotes("{'XX.name':'Bob'}"),
                processor.writeValueAsString(new JsonNullableParent()));
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void omitsMissingAndNullUnwrappedValues(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        JsonNullableParent parent = new JsonNullableParent();
        parent.child = JsonNullable.undefined();
        assertEquals("{}", processor.writeValueAsString(parent));
        parent.child = JsonNullable.ofNull();
        assertEquals("{}", processor.writeValueAsString(parent));
        parent.child = null;
        assertEquals("{}", processor.writeValueAsString(parent));
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void composesNameTransformersAndPreservesSiblings(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        Envelope envelope = new Envelope();
        String json = processor.writeValueAsString(envelope);
        assertEquals(Map.of("id", "foo", "outer.XX.name.end", "Bob"), processor.readValue(json, Map.class));
        envelope.parent = JsonNullable.undefined();
        assertEquals(aposToQuotes("{'id':'foo'}"), processor.writeValueAsString(envelope));
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void keepsNestedPropertyWhenUnwrappingIsDisabled(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        assertEquals(aposToQuotes("{'child':{'name':'Bob'}}"),
                processor.writeValueAsString(new DisabledUnwrapping()));
    }

    // A scalar serializer cannot unwrap. The nullable writer must still omit undefined().
    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void preservesUndefinedWhenSerializerCannotUnwrap(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        Scalar bean = new Scalar();
        assertEquals("{}", processor.writeValueAsString(bean));
        bean.value = JsonNullable.of("Bob");
        assertEquals(aposToQuotes("{'value':'Bob'}"), processor.writeValueAsString(bean));
    }

    @ParameterizedTest
    @MethodSource("jsonProcessors")
    void fallsBackToNamedPropertiesForNonUnwrappingSerializers(JsonProcessor processor) throws Exception {
        processor.mapperWithModule();
        assertEquals(aposToQuotes("{'counts':{'one':1}}"), processor.writeValueAsString(new Counts()));

        Dynamic bean = new Dynamic();
        bean.value = JsonNullable.of(new Child());
        assertEquals(aposToQuotes("{'child.name':'Bob'}"), processor.writeValueAsString(bean));
        bean.value = JsonNullable.of("Bob");
        assertEquals(aposToQuotes("{'value':'Bob'}"), processor.writeValueAsString(bean));
        bean.value = JsonNullable.of(List.of(1));
        assertEquals(aposToQuotes("{'value':[1]}"), processor.writeValueAsString(bean));
        bean.value = JsonNullable.of(new Child());
        assertEquals(aposToQuotes("{'child.name':'Bob'}"), processor.writeValueAsString(bean));
    }

    // for [datatype-jdk8#26]
    @Test
    void propagatesPrefixToJackson2Schema() throws Exception {
        final ObjectMapper mapper = mapperWithJackson2Module();

        final AtomicReference<String> propertyName = new AtomicReference<String>();
        mapper.acceptJsonFormatVisitor(JsonNullableParent.class, new JsonFormatVisitorWrapper.Base(new DefaultSerializerProvider.Impl()) {
            @Override
            public JsonObjectFormatVisitor expectObjectFormat(JavaType type) {
                return new JsonObjectFormatVisitor.Base(getProvider()) {
                    @Override
                    public void optionalProperty(BeanProperty prop) {
                        propertyName.set(prop.getName());
                    }
                };
            }
        });

        assertEquals("XX.name", propertyName.get());
    }

    @Test
    void propagatesPrefixToJackson3Schema() {
        AtomicReference<String> propertyName = new AtomicReference<>();
        mapperWithJackson3Module().acceptJsonFormatVisitor(JsonNullableParent.class,
                new tools.jackson.databind.jsonFormatVisitors.JsonFormatVisitorWrapper.Base() {
                    @Override
                    public tools.jackson.databind.jsonFormatVisitors.JsonObjectFormatVisitor expectObjectFormat(
                            tools.jackson.databind.JavaType type) {
                        return new tools.jackson.databind.jsonFormatVisitors.JsonObjectFormatVisitor.Base(getContext()) {
                            @Override
                            public void optionalProperty(tools.jackson.databind.BeanProperty prop) {
                                propertyName.set(prop.getName());
                            }
                        };
                    }
                });
        assertEquals("XX.name", propertyName.get());
    }
}
