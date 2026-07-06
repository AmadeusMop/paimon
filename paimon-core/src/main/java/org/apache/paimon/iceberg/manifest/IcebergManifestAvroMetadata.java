/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.paimon.iceberg.manifest;

import org.apache.paimon.format.FormatFileMetadata;
import org.apache.paimon.iceberg.manifest.IcebergManifestFileMeta.Content;
import org.apache.paimon.iceberg.metadata.IcebergDataField;
import org.apache.paimon.iceberg.metadata.IcebergPartitionField;
import org.apache.paimon.iceberg.metadata.IcebergPartitionSpec;
import org.apache.paimon.iceberg.metadata.IcebergSchema;
import org.apache.paimon.utils.JsonSerdeUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Avro file-header metadata for an Iceberg manifest file ({@code *-m*.avro}).
 *
 * <p>This is distinct from {@link IcebergManifestFileMeta}, which is a manifest-list entry stored
 * in {@code snap-*.avro}. Iceberg readers such as ClickHouse require the keys below in each
 * manifest file's Avro header:
 *
 * <ul>
 *   <li>{@value #SCHEMA}
 *   <li>{@value #SCHEMA_ID}
 *   <li>{@value #PARTITION_SPEC}
 *   <li>{@value #PARTITION_SPEC_ID}
 *   <li>{@value #FORMAT_VERSION}
 *   <li>{@value #CONTENT}
 * </ul>
 */
public final class IcebergManifestAvroMetadata {

    public static final String SCHEMA = "schema";
    public static final String SCHEMA_ID = "schema-id";
    public static final String PARTITION_SPEC = "partition-spec";
    public static final String PARTITION_SPEC_ID = "partition-spec-id";
    public static final String FORMAT_VERSION = "format-version";
    public static final String CONTENT = "content";

    private final String schemaJson;
    private final int schemaId;
    private final String partitionSpecFieldsJson;
    private final int partitionSpecId;
    private final int formatVersion;
    private final Content content;

    private IcebergManifestAvroMetadata(
            String schemaJson,
            int schemaId,
            String partitionSpecFieldsJson,
            int partitionSpecId,
            int formatVersion,
            Content content) {
        this.schemaJson = schemaJson;
        this.schemaId = schemaId;
        this.partitionSpecFieldsJson = partitionSpecFieldsJson;
        this.partitionSpecId = partitionSpecId;
        this.formatVersion = formatVersion;
        this.content = content;
    }

    public static IcebergManifestAvroMetadata create(
            IcebergSchema icebergSchema,
            List<IcebergPartitionField> partitionFields,
            int formatVersion,
            Content content) {
        return new IcebergManifestAvroMetadata(
                icebergSchema.toJson(),
                icebergSchema.schemaId(),
                partitionSpecFieldsJson(partitionFields),
                IcebergPartitionSpec.SPEC_ID,
                formatVersion,
                content);
    }

    public static List<IcebergPartitionField> partitionFields(
            List<String> partitionKeys, IcebergSchema icebergSchema) {
        Map<String, IcebergDataField> fieldsByName = new HashMap<>();
        for (IcebergDataField field : icebergSchema.fields()) {
            fieldsByName.put(field.name(), field);
        }

        List<IcebergPartitionField> result = new ArrayList<>();
        int fieldId = IcebergPartitionField.FIRST_FIELD_ID;
        for (String partitionKey : partitionKeys) {
            result.add(new IcebergPartitionField(fieldsByName.get(partitionKey), fieldId));
            fieldId++;
        }
        return result;
    }

    /** JSON array of partition fields only (not the full partition spec object). */
    public static String partitionSpecFieldsJson(List<IcebergPartitionField> partitionFields) {
        if (partitionFields.isEmpty()) {
            return "[]";
        }
        return JsonSerdeUtil.toJson(partitionFields);
    }

    public FormatFileMetadata toFormatFileMetadata() {
        return FormatFileMetadata.builder()
                .put(SCHEMA, schemaJson)
                .put(SCHEMA_ID, String.valueOf(schemaId))
                .put(PARTITION_SPEC, partitionSpecFieldsJson)
                .put(PARTITION_SPEC_ID, String.valueOf(partitionSpecId))
                .put(FORMAT_VERSION, String.valueOf(formatVersion))
                .put(CONTENT, content == Content.DATA ? "data" : "deletes")
                .build();
    }

    public String schemaJson() {
        return schemaJson;
    }

    public int schemaId() {
        return schemaId;
    }

    public String partitionSpecFieldsJson() {
        return partitionSpecFieldsJson;
    }

    public int partitionSpecId() {
        return partitionSpecId;
    }

    public int formatVersion() {
        return formatVersion;
    }

    public Content content() {
        return content;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof IcebergManifestAvroMetadata)) {
            return false;
        }
        IcebergManifestAvroMetadata that = (IcebergManifestAvroMetadata) o;
        return schemaId == that.schemaId
                && partitionSpecId == that.partitionSpecId
                && formatVersion == that.formatVersion
                && content == that.content
                && Objects.equals(schemaJson, that.schemaJson)
                && Objects.equals(partitionSpecFieldsJson, that.partitionSpecFieldsJson);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                schemaJson,
                schemaId,
                partitionSpecFieldsJson,
                partitionSpecId,
                formatVersion,
                content);
    }
}
