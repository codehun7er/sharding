package com.codehun7er.common.protocol

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class Envelope(
    var requestId: String? = null,
    var type: MessageType? = null,
    var status: StatusCode? = null,
    var errorCode: ErrorCode? = null,
    var errorMessage: String? = null,

    var key: String? = null,
    var value: String? = null,
    var keys: List<String>? = null,
    var dumpData: Map<String, String>? = null,

    var nodeId: String? = null,
    var host: String? = null,
    var port: Int? = null,

    var strategy: String? = null,
    var count: Int? = null,
    var boundaries: List<String>? = null,
    var force: Boolean? = null,

    var nodes: List<NodeEndpoint>? = null,
    var currentStrategy: String? = null,
    var vnodeCount: Int? = null,
    var migrated: Int? = null,
    var total: Int? = null,
    var migrationTimeMs: Long? = null,

    var nodeKeyCount: Map<String, Int>? = null,
    var stddevMean: Double? = null,
    var maxOverAvg: Double? = null,

    var ringPositions: Map<String, List<Long>>? = null,

    var nodeDumps: Map<String, Map<String, String>>? = null
) {
    companion object {
        fun okResponse(requestId: String?): Envelope =
            Envelope(requestId = requestId, status = StatusCode.OK)

        fun errorResponse(requestId: String?, errorCode: ErrorCode, errorMessage: String): Envelope =
            Envelope(requestId = requestId, status = StatusCode.ERROR, errorCode = errorCode, errorMessage = errorMessage)

        fun valueResponse(requestId: String?, value: String): Envelope =
            Envelope(requestId = requestId, status = StatusCode.OK, value = value)

        fun keysResponse(requestId: String?, keys: List<String>): Envelope =
            Envelope(requestId = requestId, status = StatusCode.OK, keys = keys)

        fun dumpResponse(requestId: String?, dumpData: Map<String, String>): Envelope =
            Envelope(requestId = requestId, status = StatusCode.OK, dumpData = LinkedHashMap(dumpData))
    }
}
