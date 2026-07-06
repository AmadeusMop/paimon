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
import org.apache.paimon.iceberg.metadata.IcebergSchema;
import org.apache.paimon.types.DataField;
import org.apache.paimon.types.DataTypes;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests for {@link IcebergManifestAvroMetadata}. */
public class IcebergManifestAvroMetadataTest {

    @Test
    public void testUnpartitionedMetadata() {
        IcebergSchema schema =
                new IcebergSchema(
                        0,
                        List.of(new IcebergDataField(new DataField(0, "id", DataTypes.BIGINT()))));

        IcebergManifestAvroMetadata metadata =
                IcebergManifestAvroMetadata.create(
                        schema, Collections.emptyList(), 2, Content.DATA);

        assertThat(metadata.partitionSpecFieldsJson()).isEqualTo("[]");
        assertThat(metadata.schemaJson()).contains("\"schema-id\"");
        assertThat(metadata.schemaId()).isZero();
        assertThat(metadata.formatVersion()).isEqualTo(2);
        assertThat(metadata.content()).isEqualTo(Content.DATA);

        FormatFileMetadata fileMetadata = metadata.toFormatFileMetadata();
        assertThat(fileMetadata.asMap())
                .containsEntry(IcebergManifestAvroMetadata.SCHEMA, metadata.schemaJson())
                .containsEntry(IcebergManifestAvroMetadata.SCHEMA_ID, "0")
                .containsEntry(IcebergManifestAvroMetadata.PARTITION_SPEC, "[]")
                .containsEntry(IcebergManifestAvroMetadata.PARTITION_SPEC_ID, "0")
                .containsEntry(IcebergManifestAvroMetadata.FORMAT_VERSION, "2")
                .containsEntry(IcebergManifestAvroMetadata.CONTENT, "data");
        assertThat(fileMetadata.asMap().get(IcebergManifestAvroMetadata.SCHEMA))
                .contains("\"schema-id\"");
    }

    @Test
    public void testDeleteManifestMetadata() {
        IcebergSchema schema =
                new IcebergSchema(
                        1,
                        List.of(new IcebergDataField(new DataField(0, "id", DataTypes.BIGINT()))));

        IcebergManifestAvroMetadata metadata =
                IcebergManifestAvroMetadata.create(
                        schema, Collections.emptyList(), 2, Content.DELETES);

        assertThat(metadata.toFormatFileMetadata().asMap())
                .containsEntry(IcebergManifestAvroMetadata.SCHEMA_ID, "1")
                .containsEntry(IcebergManifestAvroMetadata.CONTENT, "deletes");
    }
}
