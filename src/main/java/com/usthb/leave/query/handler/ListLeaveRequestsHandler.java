package com.usthb.leave.query.handler;

import com.usthb.leave.command.repository.LeaveRequestWriteRepository;
import com.usthb.leave.infrastructure.mapper.LeaveRequestViewMapper;
import com.usthb.leave.query.api.ListLeaveRequestsQuery;
import com.usthb.leave.query.model.LeaveRequestView;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ListLeaveRequestsHandler {

    private final LeaveRequestWriteRepository writeRepository;
    private final LeaveRequestViewMapper mapper;

    public List<LeaveRequestView> handle(ListLeaveRequestsQuery query) {
        log.debug("Listing leave requests: employeeId={}, status={}, leaveType={}",
                query.getEmployeeId(), query.getStatus(), query.getLeaveType());

        PageRequest pageable = PageRequest.of(
                query.getPage(), query.getSize(),
                Sort.by(Sort.Direction.valueOf(query.getSortDirection()), query.getSortBy())
        );

        return writeRepository.findWithFilters(
                        query.getEmployeeId(),
                        query.getStatus(),
                        query.getLeaveType(),
                        query.getStartDate(),
                        query.getEndDate(),
                        pageable
                )
                .stream()
                .map(mapper::toView)
                .collect(Collectors.toList());
    }

    public long count(ListLeaveRequestsQuery query) {
        return writeRepository.countWithFilters(
                query.getEmployeeId(),
                query.getStatus(),
                query.getLeaveType(),
                query.getStartDate(),
                query.getEndDate()
        );
    }
}
