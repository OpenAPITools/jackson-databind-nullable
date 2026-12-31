package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.jsontype.TypeSerializer;
import com.fasterxml.jackson.databind.ser.std.ReferenceTypeSerializer;
import com.fasterxml.jackson.databind.type.ReferenceType;
import com.fasterxml.jackson.databind.util.NameTransformer;

import java.io.IOException;

public class JsonNullableJackson2Serializer extends ReferenceTypeSerializer<JsonNullable<?>> {

    private static final long serialVersionUID = 1L;

    /*
    /**********************************************************
    /* Constructors, factory methods
    /**********************************************************
     */

    protected JsonNullableJackson2Serializer(ReferenceType fullType, boolean staticTyping,
                                             TypeSerializer vts, JsonSerializer<Object> ser) {
        super(fullType, staticTyping, vts, ser);
    }

    protected JsonNullableJackson2Serializer(JsonNullableJackson2Serializer base, BeanProperty property,
                                             TypeSerializer vts, JsonSerializer<?> valueSer, NameTransformer unwrapper,
                                             Object suppressableValue)
    {
        // Keep suppressNulls to false to always serialize JsonNullable[null]
        super(base, property, vts, valueSer, unwrapper,
                suppressableValue, false);
    }

    @Override
    protected ReferenceTypeSerializer<JsonNullable<?>> withResolved(BeanProperty prop,
                                                                    TypeSerializer vts, JsonSerializer<?> valueSer,
                                                                    NameTransformer unwrapper)
    {
        return new JsonNullableJackson2Serializer(this, prop, vts, valueSer, unwrapper,
                _suppressableValue);
    }

    @Override
    public ReferenceTypeSerializer<JsonNullable<?>> withContentInclusion(Object suppressableValue,
                                                                         boolean suppressNulls)
    {
        return new JsonNullableJackson2Serializer(this, _property, _valueTypeSerializer,
                _valueSerializer, _unwrapper,
                suppressableValue);
    }

    @Override
    public void serialize(JsonNullable<?> ref, JsonGenerator gen, SerializerProvider provider) throws IOException {
        writeFallbackName(ref, gen, provider);
        super.serialize(ref, gen, provider);
    }

    @Override
    public void serializeWithType(JsonNullable<?> ref, JsonGenerator gen, SerializerProvider provider,
                                  TypeSerializer typeSer) throws IOException {
        writeFallbackName(ref, gen, provider);
        super.serializeWithType(ref, gen, provider, typeSer);
    }

    // With dynamic content the writer skips the property name before Jackson
    // knows whether the value can unwrap. Resolve into the same cache used by
    // ReferenceTypeSerializer and restore the name for e.g. maps and scalars.
    private void writeFallbackName(JsonNullable<?> ref, JsonGenerator gen, SerializerProvider provider) throws IOException {
        if (_unwrapper == null || _valueSerializer != null || _property == null) {
            return;
        }
        Object value = ref.orElse(null);
        if (value == null) {
            return;
        }
        Class<?> raw = value.getClass();
        JsonSerializer<Object> ser = _dynamicSerializers.serializerFor(raw);
        if (ser == null) {
            ser = _referredType.hasGenericTypes()
                    ? provider.findPrimaryPropertySerializer(
                            provider.constructSpecializedType(_referredType, raw), _property)
                    : provider.findPrimaryPropertySerializer(raw, _property);
            ser = ser.unwrappingSerializer(_unwrapper);
            _dynamicSerializers = _dynamicSerializers.newWith(raw, ser);
        }
        if (!ser.isUnwrappingSerializer()) {
            gen.writeFieldName(_property.getName());
        }
    }

    /*
    /**********************************************************
    /* Abstract method impls
    /**********************************************************
     */

    @Override
    protected boolean _isValuePresent(JsonNullable<?> value) {
        return value.isPresent();
    }

    @Override
    protected Object _getReferenced(JsonNullable<?> value) {
        return value.get();
    }

    @Override
    protected Object _getReferencedIfPresent(JsonNullable<?> value) {
        return value.isPresent() ? value.get() : null;
    }
}
