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

package org.apache.paimon.iceberg.metadata;

import org.apache.paimon.schema.TableSchema;
import org.apache.paimon.table.SpecialFields;
import org.apache.paimon.types.DataField;
import org.apache.paimon.types.DataTypes;
import org.apache.paimon.types.RowType;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests for {@link IcebergSchema}. */
public class IcebergSchemaTest {

    @Test
    public void testAppendOnlySchemaUsesLogicalFields() {
        RowType rowType =
                RowType.of(
                        new DataField(0, "k", DataTypes.INT()),
                        new DataField(1, "v", DataTypes.INT()));
        TableSchema tableSchema =
                new TableSchema(
                        0,
                        0,
                        rowType.getFields(),
                        1,
                        Collections.emptyList(),
                        Collections.emptyList(),
                        Collections.emptyMap(),
                        "",
                        0);

        IcebergSchema icebergSchema = IcebergSchema.create(tableSchema);

        assertThat(icebergSchema.fields()).hasSize(2);
        assertThat(icebergSchema.fields().stream().map(IcebergDataField::name))
                .containsExactly("k", "v");
    }

    @Test
    public void testPrimaryKeySchemaUsesPhysicalDataFileFields() {
        RowType rowType =
                RowType.of(
                        new DataField(
                                0, "utc_hour_start", DataTypes.TIMESTAMP_WITH_LOCAL_TIME_ZONE(3)),
                        new DataField(1, "store_id", DataTypes.STRING()),
                        new DataField(2, "amount", DataTypes.BIGINT()));
        TableSchema tableSchema =
                new TableSchema(
                        0,
                        0,
                        rowType.getFields(),
                        2,
                        Collections.emptyList(),
                        List.of("utc_hour_start", "store_id"),
                        Collections.emptyMap(),
                        "",
                        0);

        IcebergSchema icebergSchema = IcebergSchema.create(tableSchema);
        List<String> fieldNames =
                icebergSchema.fields().stream()
                        .map(IcebergDataField::name)
                        .collect(Collectors.toList());

        assertThat(fieldNames)
                .containsExactly(
                        "_KEY_utc_hour_start",
                        "_KEY_store_id",
                        "_SEQUENCE_NUMBER",
                        "_VALUE_KIND",
                        "utc_hour_start",
                        "store_id",
                        "amount");

        assertThat(icebergSchema.fields().stream().map(IcebergDataField::id))
                .contains(
                        SpecialFields.KEY_FIELD_ID_START,
                        SpecialFields.KEY_FIELD_ID_START + 1,
                        SpecialFields.SEQUENCE_NUMBER.id(),
                        SpecialFields.VALUE_KIND.id(),
                        0,
                        1,
                        2);

        assertThat(icebergSchema.highestFieldId()).isEqualTo(SpecialFields.SEQUENCE_NUMBER.id());
    }
}
