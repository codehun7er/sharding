package com.codehun7er.router.handlers

import com.codehun7er.common.protocol.Envelope
import com.codehun7er.common.net.MessageHandler
import com.codehun7er.router.migration.MigrationService

class MigrateDataHandler(private val migrationService: MigrationService) : MessageHandler {
    override fun handle(request: Envelope): Envelope {
        val result = migrationService.fullRebalance()
        return Envelope.okResponse(request.requestId).copy(
            migrated = result.migrated,
            total = result.total,
            migrationTimeMs = result.timeMs
        )
    }
}
