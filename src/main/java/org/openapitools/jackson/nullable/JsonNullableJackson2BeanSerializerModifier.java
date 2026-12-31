package org.openapitools.jackson.nullable;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.util.NameTransformer;

import java.util.List;

public class JsonNullableJackson2BeanSerializerModifier extends BeanSerializerModifier
{
    @Override
    public List<BeanPropertyWriter> changeProperties(SerializationConfig config,
                                                     BeanDescription beanDesc,
                                                     List<BeanPropertyWriter> beanProperties)
    {
        for (int i = 0; i < beanProperties.size(); ++i) {
            final BeanPropertyWriter writer = beanProperties.get(i);
            JavaType type = writer.getType();
            if (type.isTypeOrSubTypeOf(JsonNullable.class)) {
                BeanPropertyWriter nullableWriter = new JsonNullableJackson2BeanPropertyWriter(writer);
                // Jackson applied @JsonUnwrapped before changeProperties. The copy above
                // keeps the property metadata but loses the unwrapping name transformer.
                NameTransformer unwrapper = writer.isUnwrapping() && writer.getMember() != null
                        ? config.getAnnotationIntrospector().findUnwrappingNameTransformer(writer.getMember())
                        : null;
                beanProperties.set(i, unwrapper == null ? nullableWriter : nullableWriter.unwrappingWriter(unwrapper));
            }
        }
        return beanProperties;
    }
}