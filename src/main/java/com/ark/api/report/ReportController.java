package com.ark.api.report;

import com.ark.api.common.PageResponse;
import com.ark.api.error.ProblemResponse;
import com.ark.application.report.ReportService;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.PathVariable;
import io.micronaut.http.annotation.RequestBean;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Read-only reports. Cross-entity reports live under {@code /v1/reports}; reports about one fund or
 * investor live under that resource. Dates are transaction dates; deleted rows never count.
 */
@Tag(name = "Reports")
@Controller("/v1")
@ExecuteOn(TaskExecutors.BLOCKING)
public class ReportController {

    private static final String PROBLEM = "application/problem+json";

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(operationId = "getFundActivityReport", summary = "Fund activity for a period",
            description = "Totals per transaction type, credits, debits and net flow for every fund in the period, "
                    + "including funds without activity. Ordered by fund name.")
    @ApiResponse(responseCode = "200", description = "One page of funds")
    @ApiResponse(responseCode = "400", description = "Missing or invalid dates, filters or paging",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/reports/fund-activity")
    public PageResponse<FundActivityResponse> fundActivity(@Valid @RequestBean FundActivityRequest request) {
        return ReportApiMapper.toFundActivity(reportService.fundActivity(
                ReportApiMapper.toFilter(request), ReportApiMapper.toPage(request.page(), request.size())));
    }

    @Operation(operationId = "getInvestorBalancesReport", summary = "Investor balances as of a date",
            description = "Net position (credits - debits) of each investor in each fund, from transactions dated "
                    + "on or before asOf. One row per investor and fund, never summed across currencies. "
                    + "Ordered by investor name, then fund name.")
    @ApiResponse(responseCode = "200", description = "One page of balances")
    @ApiResponse(responseCode = "400", description = "Invalid date, filter or paging",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/reports/investor-balances")
    public PageResponse<InvestorBalanceResponse> investorBalances(@Valid @RequestBean InvestorBalancesRequest request) {
        return ReportApiMapper.toInvestorBalances(reportService.investorBalances(
                ReportApiMapper.toFilter(request), ReportApiMapper.toPage(request.page(), request.size())));
    }

    @Operation(operationId = "getFundMonthlyFlows", summary = "A fund's monthly flows with a cumulative total",
            description = "Credits, debits and net flow per month, plus the cumulative net since the fund's first "
                    + "transaction. Every month in the range is returned, with zeros when there was no activity.")
    @ApiResponse(responseCode = "200", description = "The fund's monthly flows",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = FundMonthlyFlowsResponse.class)))
    @ApiResponse(responseCode = "400", description = "Missing or invalid months, from after to, or more than 120 months",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such fund, or it was deleted",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/funds/{fundId}/monthly-flows")
    public FundMonthlyFlowsResponse fundMonthlyFlows(@Parameter(description = "Fund id") @PathVariable Long fundId,
                                                     @Valid @RequestBean MonthlyFlowsRequest request) {
        return ReportApiMapper.toResponse(reportService.fundMonthlyFlows(
                fundId, ReportApiMapper.month(request.from()), ReportApiMapper.month(request.to())));
    }

    @Operation(operationId = "getInvestorStatement", summary = "An investor's statement for one fund",
            description = "Opening balance, the period's transactions with a running balance (ordered by date, "
                    + "then id), totals and closing balance. Totals cover the whole period; lines are paginated.")
    @ApiResponse(responseCode = "200", description = "The statement",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = InvestorStatementResponse.class)))
    @ApiResponse(responseCode = "400", description = "Missing fundId or dates, dateFrom after dateTo, or bad paging",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @ApiResponse(responseCode = "404", description = "No such investor or fund, or it was deleted",
            content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemResponse.class)))
    @Get("/investors/{investorId}/statement")
    public InvestorStatementResponse investorStatement(
            @Parameter(description = "Investor id") @PathVariable Long investorId,
            @Valid @RequestBean InvestorStatementRequest request) {
        return ReportApiMapper.toResponse(reportService.investorStatement(investorId, request.fundId(),
                request.dateFrom(), request.dateTo(), ReportApiMapper.toPage(request.page(), request.size())));
    }
}
