package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.io.SerializedString;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ser.BeanPropertyWriter;
import tools.jackson.databind.ser.bean.UnwrappingBeanPropertyWriter;
import tools.jackson.databind.util.NameTransformer;

public class UnwrappingJsonNullableJackson3BeanPropertyWriter extends UnwrappingBeanPropertyWriter {

    /**
     * Whether <code>null</code> values of this property are suppressed
     * (property omitted entirely) when serializing; {@code false} keeps
     * pre-existing behavior where only {@code undefined()} is omitted.
     * An explicit {@code @JsonInclude(Include.ALWAYS)} on the property takes
     * precedence and keeps the property in the output.
     */
    protected final boolean _allowSuppressNulls;

    public UnwrappingJsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base,
                                                            NameTransformer transformer) {
        this(base, transformer, false);
    }

    public UnwrappingJsonNullableJackson3BeanPropertyWriter(BeanPropertyWriter base,
                                                            NameTransformer transformer,
                                                            boolean allowSuppressNulls) {
        super(base, transformer);
        _allowSuppressNulls = allowSuppressNulls;
    }

    protected UnwrappingJsonNullableJackson3BeanPropertyWriter(UnwrappingBeanPropertyWriter base,
                                                               NameTransformer transformer, SerializedString name) {
        this(base, transformer, name,
                (base instanceof UnwrappingJsonNullableJackson3BeanPropertyWriter)
                        && ((UnwrappingJsonNullableJackson3BeanPropertyWriter) base)._allowSuppressNulls);
    }

    protected UnwrappingJsonNullableJackson3BeanPropertyWriter(UnwrappingBeanPropertyWriter base,
                                                               NameTransformer transformer, SerializedString name,
                                                               boolean allowSuppressNulls) {
        super(base, transformer, name);
        _allowSuppressNulls = allowSuppressNulls;
    }

    @Override
    protected UnwrappingBeanPropertyWriter _new(NameTransformer transformer, SerializedString newName) {
        return new UnwrappingJsonNullableJackson3BeanPropertyWriter(this, transformer, newName,
                _allowSuppressNulls);
    }

    @Override
    public void serializeAsProperty(Object bean, JsonGenerator gen, SerializationContext prov) throws Exception {
        Object value = get(bean);
        if (JsonNullable.undefined().equals(value) || (_nullSerializer == null && value == null)) {
            return;
        }
        if (_allowSuppressNulls && (value == null || ((JsonNullable<?>) value).isNull())
                && !_isExplicitAlwaysInclude()) {
            return;
        }
        super.serializeAsProperty(bean, gen, prov);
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
