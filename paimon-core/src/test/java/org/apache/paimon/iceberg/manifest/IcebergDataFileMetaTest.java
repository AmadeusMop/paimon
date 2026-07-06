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

import org.apache.paimon.TestKeyValueGenerator;
import org.apache.paimon.data.BinaryRow;
import org.apache.paimon.data.BinaryRowWriter;
import org.apache.paimon.data.BinaryString;
import org.apache.paimon.data.InternalMap;
import org.apache.paimon.iceberg.metadata.IcebergSchema;
import org.apache.paimon.schema.TableSchema;
import org.apache.paimon.stats.SimpleStats;
import org.apache.paimon.types.DataField;
import org.apache.paimon.types.DataTypes;
import org.apache.paimon.types.RowType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.apache.paimon.data.BinaryArray.fromLongArray;
import static org.assertj.core.api.Assertions.assertThat;

class IcebergDataFileMetaTest {

    @Test
    @DisplayName("Test partition is a required field")
    void testPartitionIsNotNull() {
        RowType partitionType = TestKeyValueGenerator.SINGLE_PARTITIONED_PART_TYPE;
        RowType schema = IcebergDataFileMeta.schema(partitionType);
        List<DataField> fields = schema.getFields();

        Optional<DataField> partitionField = fields.stream().filter(f -> f.id() == 102).findFirst();

        assertThat(partitionField).isPresent();
        assertThat(partitionField.get().name()).isEqualTo("partition");
        assertThat(partitionField.get().type()).isEqualTo(partitionType.notNull());
    }

    @Test
    @DisplayName("Primary-key physical schema stats map to logical value stats only")
    void testCreateWithPrimaryKeyPhysicalSchemaAndNullStatsColumns() {
        RowType rowType =
                RowType.of(
                        new DataField(0, "k", DataTypes.INT()),
                        new DataField(1, "v", DataTypes.STRING()));
        TableSchema tableSchema =
                new TableSchema(
                        0,
                        0,
                        rowType.getFields(),
                        1,
                        Collections.emptyList(),
                        List.of("k"),
                        Collections.emptyMap(),
                        "",
                        0);
        IcebergSchema icebergSchema = IcebergSchema.create(tableSchema);

        BinaryRow minValues = binaryRow(1, BinaryString.fromString("a"));
        BinaryRow maxValues = binaryRow(2, BinaryString.fromString("z"));
        SimpleStats stats =
                new SimpleStats(minValues, maxValues, fromLongArray(new Long[] {0L, 0L}));

        IcebergDataFileMeta fileMeta =
                IcebergDataFileMeta.create(
                        IcebergDataFileMeta.Content.DATA,
                        "path.parquet",
                        "parquet",
                        BinaryRow.EMPTY_ROW,
                        10,
                        100,
                        icebergSchema,
                        stats,
                        null);

        InternalMap lowerBounds = fileMeta.lowerBounds();
        assertThat(lowerBounds).isNotNull();
        assertThat(lowerBounds.size()).isEqualTo(2);
    }

    @Test
    @DisplayName("Stats index map skips key and system columns when statsColumns is null")
    void testBuildStatsIndexMapForPrimaryKeySchema() {
        RowType rowType =
                RowType.of(
                        new DataField(0, "k", DataTypes.INT()),
                        new DataField(1, "v", DataTypes.STRING()));
        TableSchema tableSchema =
                new TableSchema(
                        0,
                        0,
                        rowType.getFields(),
                        1,
                        Collections.emptyList(),
                        List.of("k"),
                        Collections.emptyMap(),
                        "",
                        0);
        IcebergSchema icebergSchema = IcebergSchema.create(tableSchema);

        Map<String, Integer> indexMap = IcebergDataFileMeta.buildStatsIndexMap(icebergSchema, null);

        assertThat(indexMap)
                .containsEntry("k", 0)
                .containsEntry("v", 1)
                .doesNotContainKey("_KEY_k")
                .doesNotContainKey("_SEQUENCE_NUMBER")
                .doesNotContainKey("_VALUE_KIND");
    }

    private static BinaryRow binaryRow(int k, BinaryString v) {
        BinaryRow row = new BinaryRow(2);
        BinaryRowWriter writer = new BinaryRowWriter(row);
        writer.writeInt(0, k);
        writer.writeString(1, v);
        writer.complete();
        return row;
    }
}
