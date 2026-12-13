package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.PropertyName;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.util.NameTransformer;

public class JsonNullableJackson3BeanPropertyWriter extends BeanPropertyWriter {

    /**
     * Whether <code>null</code> values of this property are suppressed
     * (property omitted entirely) when serializing; {@code false} keeps
     * pre-existing behavior where only {@code undefined()} is omitted.
     * An explicit {@code @JsonInclude(Include.ALWAYS)} on the property takes
     * precedence and keeps the property in the output.
     */
    protected final boolean _allowSuppressNulls;

    protected JsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base) {
        this(base, false);
    }

    protected JsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base, boolean allowSuppressNulls) {
        super(base);
        _allowSuppressNulls = allowSuppressNulls;
    }

    /**
     * Constructor variant kept for source and binary compatibility with subclasses
     * written before {@code allowSuppressNulls} was introduced: it mirrors the
     * protected two-argument constructor of Jackson's own {@link BeanPropertyWriter}
     * and delegates to
     * {@link #JsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter, PropertyName, boolean)}
     * with {@code allowSuppressNulls} defaulting to {@code false}, preserving the
     * pre-existing serialization behavior.
     */
    protected JsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base, PropertyName newName) {
        this(base, newName, false);
    }

    protected JsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base, PropertyName newName,
                                                     boolean allowSuppressNulls) {
        super(base, newName);
        _allowSuppressNulls = allowSuppressNulls;
    }

    @Override
    protected BeanPropertyWriter _new(PropertyName newName) {
        return new JsonNullableJackson3BeanPropertyWriter(this, newName, _allowSuppressNulls);
    }

    @Override
    public BeanPropertyWriter unwrappingWriter(NameTransformer unwrapper) {
        return new UnwrappingJsonNullableJackson3BeanPropertyWriter(this, unwrapper, _allowSuppressNulls);
    }

    @Override
    public void serializeAsProperty(Object bean, JsonGenerator jgen, SerializationContext ctxt) throws Exception {
        Object value = get(bean);
        if (JsonNullable.undefined().equals(value) || (_nullSerializer == null && value == null)) {
            return;
        }
        if (_allowSuppressNulls && (value == null || ((JsonNullable<?>) value).isNull())
                && !_isExplicitAlwaysInclude()) {
            return;
        }
        super.serializeAsProperty(bean, jgen, ctxt);
    }

    /**
     * Whether the property accessor carries an explicit
     * {@code @JsonInclude(Include.ALWAYS)}, in which case the property is an
     * escape hatch that keeps its {@code null} value in the output even when
     * {@code allowSuppressNulls} is enabled.
     */
    private boolean _isExplicitAlwaysInclude() {
        JsonInclude incl = getAnnotation(JsonInclude.class);
        return incl != null && incl.value() == JsonInclude.Include.ALWAYS;
    }

}
