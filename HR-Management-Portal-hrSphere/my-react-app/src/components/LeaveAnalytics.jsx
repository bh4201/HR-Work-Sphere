import React, { useState, useEffect } from 'react';
import { leaveAPI } from '../services/api';

function LeaveAnalytics() {
  const [analytics, setAnalytics] = useState({
    totalRequests: 0,
    approvedRequests: 0,
    pendingRequests: 0,
    rejectedRequests: 0,
    cancelledRequests: 0,
    averageLeaveDays: 0,
    mostCommonLeaveType: '',
    departmentStats: {},
    monthlyTrends: {},
    leaveTypeDistribution: {}
  });
  const [leaveRequests, setLeaveRequests] = useState([]);
  const [loading, setLoading] = useState(true);
  const [timeRange, setTimeRange] = useState('current-year');

  useEffect(() => {
    fetchAnalytics();
  }, [timeRange]);

  const fetchAnalytics = async () => {
    try {
      setLoading(true);
      const data = await leaveAPI.getAll();
      setLeaveRequests(data);
      calculateAnalytics(data);
    } catch (error) {
      console.error('Error fetching analytics:', error);
      setLeaveRequests([]);
    } finally {
      setLoading(false);
    }
  };

  const calculateAnalytics = (data) => {
    if (!data || data.length === 0) {
      setAnalytics({
        totalRequests: 0,
        approvedRequests: 0,
        pendingRequests: 0,
        rejectedRequests: 0,
        cancelledRequests: 0,
        averageLeaveDays: 0,
        mostCommonLeaveType: 'No data',
        departmentStats: {},
        monthlyTrends: {},
        leaveTypeDistribution: {}
      });
      return;
    }

    // Filter data based on time range
    const filteredData = filterDataByTimeRange(data);

    // Basic stats
    const totalRequests = filteredData.length;
    const approvedRequests = filteredData.filter(req => req.status === 'APPROVED').length;
    const pendingRequests = filteredData.filter(req => req.status === 'PENDING').length;
    const rejectedRequests = filteredData.filter(req => req.status === 'REJECTED').length;
    const cancelledRequests = filteredData.filter(req => req.status === 'CANCELLED').length;

    // Calculate average leave days
    let totalDays = 0;
    let requestsWithDays = 0;
    
    const leaveTypeCount = {};
    const monthlyCount = {};
    const departmentCount = {};

    filteredData.forEach(request => {
      // Extract leave days
      if (request.text && request.text.includes('Days:')) {
        try {
          const daysMatch = request.text.match(/Days:\s*(\d+)/);
          if (daysMatch) {
            totalDays += parseInt(daysMatch[1]);
            requestsWithDays++;
          }
        } catch (e) {
          console.warn('Error parsing days:', e);
        }
      }

      // Extract leave type
      if (request.text && request.text.includes('Leave Type:')) {
        try {
          const typeMatch = request.text.match(/Leave Type:\s*([^\n]+)/);
          if (typeMatch) {
            const leaveType = typeMatch[1].trim();
            leaveTypeCount[leaveType] = (leaveTypeCount[leaveType] || 0) + 1;
          }
        } catch (e) {
          console.warn('Error parsing leave type:', e);
        }
      }

      // Monthly trends
      if (request.addedDate) {
        try {
          const date = new Date(request.addedDate);
          const monthKey = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`;
          monthlyCount[monthKey] = (monthlyCount[monthKey] || 0) + 1;
        } catch (e) {
          console.warn('Error parsing date:', e);
        }
      }

      // Department stats (if position indicates department)
      if (request.position) {
        const dept = extractDepartmentFromPosition(request.position);
        departmentCount[dept] = (departmentCount[dept] || 0) + 1;
      }
    });

    const averageLeaveDays = requestsWithDays > 0 ? Math.round(totalDays / requestsWithDays * 100) / 100 : 0;
    
    // Find most common leave type
    const mostCommonLeaveType = Object.keys(leaveTypeCount).length > 0 
      ? Object.keys(leaveTypeCount).reduce((a, b) => leaveTypeCount[a] > leaveTypeCount[b] ? a : b)
      : 'No data';

    setAnalytics({
      totalRequests,
      approvedRequests,
      pendingRequests,
      rejectedRequests,
      cancelledRequests,
      averageLeaveDays,
      mostCommonLeaveType,
      departmentStats: departmentCount,
      monthlyTrends: monthlyCount,
      leaveTypeDistribution: leaveTypeCount
    });
  };

  const filterDataByTimeRange = (data) => {
    const now = new Date();
    const currentYear = now.getFullYear();
    const currentMonth = now.getMonth();

    return data.filter(request => {
      if (!request.addedDate) return true;
      
      try {
        const requestDate = new Date(request.addedDate);
        
        switch (timeRange) {
          case 'current-month':
            return requestDate.getFullYear() === currentYear && requestDate.getMonth() === currentMonth;
          case 'current-quarter':
            const quarterStart = Math.floor(currentMonth / 3) * 3;
            return requestDate.getFullYear() === currentYear && 
                   requestDate.getMonth() >= quarterStart && 
                   requestDate.getMonth() < quarterStart + 3;
          case 'current-year':
            return requestDate.getFullYear() === currentYear;
          case 'last-year':
            return requestDate.getFullYear() === currentYear - 1;
          default:
            return true;
        }
      } catch (e) {
        return true;
      }
    });
  };

  const extractDepartmentFromPosition = (position) => {
    const dept = position.toLowerCase();
    if (dept.includes('developer') || dept.includes('engineer') || dept.includes('architect')) return 'Development';
    if (dept.includes('qa') || dept.includes('test')) return 'QA Testing';
    if (dept.includes('hr') || dept.includes('human')) return 'HR Team';
    if (dept.includes('network')) return 'Networking';
    if (dept.includes('security')) return 'Security';
    if (dept.includes('market') || dept.includes('sales')) return 'Sales & Marketing';
    return 'Other';
  };

  const getApprovalRate = () => {
    if (analytics.totalRequests === 0) return 0;
    return Math.round((analytics.approvedRequests / analytics.totalRequests) * 100);
  };

  const getPendingRate = () => {
    if (analytics.totalRequests === 0) return 0;
    return Math.round((analytics.pendingRequests / analytics.totalRequests) * 100);
  };

  const renderChart = (data, title, type = 'bar') => {
    const maxValue = Math.max(...Object.values(data));
    
    return (
      <div className="chart-container">
        <h6 className="chart-title">{title}</h6>
        <div className="chart">
          {Object.entries(data).map(([key, value]) => (
            <div key={key} className="chart-item">
              <div className="chart-label">{key}</div>
              <div className="chart-bar-container">
                <div 
                  className="chart-bar"
                  style={{ 
                    width: `${maxValue > 0 ? (value / maxValue) * 100 : 0}%`,
                    backgroundColor: '#007bff'
                  }}
                ></div>
                <span className="chart-value">{value}</span>
              </div>
            </div>
          ))}
        </div>
      </div>
    );
  };

  const timeRangeOptions = [
    { value: 'current-month', label: 'Current Month' },
    { value: 'current-quarter', label: 'Current Quarter' },
    { value: 'current-year', label: 'Current Year' },
    { value: 'last-year', label: 'Last Year' },
    { value: 'all-time', label: 'All Time' }
  ];

  if (loading) {
    return (
      <div className="d-flex justify-content-center align-items-center" style={{ height: '400px' }}>
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading analytics...</span>
        </div>
      </div>
    );
  }

  return (
    <div className="leave-analytics">
      <style jsx>{`
        .leave-analytics {
          background: white;
          border-radius: 8px;
          box-shadow: 0 2px 10px rgba(0,0,0,0.1);
          padding: 20px;
        }
        
        .analytics-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          margin-bottom: 25px;
          flex-wrap: wrap;
          gap: 15px;
        }
        
        .analytics-title {
          font-size: 1.5rem;
          font-weight: bold;
          color: #333;
          margin: 0;
        }
        
        .time-range-selector {
          min-width: 200px;
        }
        
        .stats-grid {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
          gap: 20px;
          margin-bottom: 30px;
        }
        
        .stat-card {
          background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
          color: white;
          padding: 20px;
          border-radius: 10px;
          box-shadow: 0 4px 15px rgba(0,0,0,0.1);
        }
        
        .stat-card.success {
          background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
        }
        
        .stat-card.warning {
          background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
        }
        
        .stat-card.danger {
          background: linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%);
        }
        
        .stat-card.info {
          background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);
        }
        
        .stat-number {
          font-size: 2.5rem;
          font-weight: bold;
          margin-bottom: 5px;
        }
        
        .stat-label {
          font-size: 0.9rem;
          opacity: 0.9;
        }
        
        .stat-icon {
          float: right;
          font-size: 2rem;
          opacity: 0.7;
        }
        
        .charts-grid {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(400px, 1fr));
          gap: 25px;
          margin-bottom: 25px;
        }
        
        .chart-container {
          background: #f8f9fa;
          padding: 20px;
          border-radius: 8px;
          border: 1px solid #e9ecef;
        }
        
        .chart-title {
          font-weight: bold;
          margin-bottom: 15px;
          color: #495057;
          text-align: center;
        }
        
        .chart-item {
          margin-bottom: 12px;
        }
        
        .chart-label {
          font-size: 0.85rem;
          color: #666;
          margin-bottom: 3px;
        }
        
        .chart-bar-container {
          display: flex;
          align-items: center;
          gap: 10px;
        }
        
        .chart-bar {
          height: 20px;
          background: #007bff;
          border-radius: 10px;
          min-width: 2px;
          transition: width 0.3s ease;
        }
        
        .chart-value {
          font-weight: bold;
          font-size: 0.85rem;
          color: #495057;
          min-width: 30px;
        }
        
        .summary-cards {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
          gap: 20px;
        }
        
        .summary-card {
          background: white;
          border: 1px solid #e9ecef;
          border-radius: 8px;
          padding: 20px;
        }
        
        .summary-card h6 {
          color: #495057;
          font-weight: bold;
          margin-bottom: 15px;
          border-bottom: 2px solid #007bff;
          padding-bottom: 5px;
        }
        
        .progress-item {
          margin-bottom: 15px;
        }
        
        .progress-label {
          display: flex;
          justify-content: space-between;
          margin-bottom: 5px;
          font-size: 0.9rem;
        }
        
        .progress-bar-custom {
          height: 8px;
          background: #e9ecef;
          border-radius: 4px;
          overflow: hidden;
        }
        
        .progress-fill {
          height: 100%;
          border-radius: 4px;
          transition: width 0.3s ease;
        }
        
        @media (max-width: 768px) {
          .analytics-header {
            flex-direction: column;
            text-align: center;
          }
          
          .stats-grid {
            grid-template-columns: 1fr;
          }
          
          .charts-grid {
            grid-template-columns: 1fr;
          }
          
          .summary-cards {
            grid-template-columns: 1fr;
          }
        }
      `}</style>

      <div className="analytics-header">
        <h2 className="analytics-title">Leave Analytics Dashboard</h2>
        <select 
          className="form-select time-range-selector"
          value={timeRange}
          onChange={(e) => setTimeRange(e.target.value)}
        >
          {timeRangeOptions.map(option => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>

      {/* Key Statistics Cards */}
      <div className="stats-grid">
        <div className="stat-card">
          <i className="fas fa-clipboard-list stat-icon"></i>
          <div className="stat-number">{analytics.totalRequests}</div>
          <div className="stat-label">Total Requests</div>
        </div>
        
        <div className="stat-card success">
          <i className="fas fa-check-circle stat-icon"></i>
          <div className="stat-number">{analytics.approvedRequests}</div>
          <div className="stat-label">Approved ({getApprovalRate()}%)</div>
        </div>
        
        <div className="stat-card warning">
          <i className="fas fa-clock stat-icon"></i>
          <div className="stat-number">{analytics.pendingRequests}</div>
          <div className="stat-label">Pending ({getPendingRate()}%)</div>
        </div>
        
        <div className="stat-card info">
          <i className="fas fa-calendar-day stat-icon"></i>
          <div className="stat-number">{analytics.averageLeaveDays}</div>
          <div className="stat-label">Avg. Days per Request</div>
        </div>
      </div>

      {/* Charts */}
      <div className="charts-grid">
        {Object.keys(analytics.leaveTypeDistribution).length > 0 && (
          renderChart(analytics.leaveTypeDistribution, 'Leave Type Distribution')
        )}
        
        {Object.keys(analytics.departmentStats).length > 0 && (
          renderChart(analytics.departmentStats, 'Requests by Department')
        )}
        
        {Object.keys(analytics.monthlyTrends).length > 0 && (
          renderChart(analytics.monthlyTrends, 'Monthly Trends')
        )}
      </div>

      {/* Summary Cards */}
      <div className="summary-cards">
        <div className="summary-card">
          <h6><i className="fas fa-chart-pie me-2"></i>Request Status Breakdown</h6>
          
          <div className="progress-item">
            <div className="progress-label">
              <span>Approved</span>
              <span>{analytics.approvedRequests}</span>
            </div>
            <div className="progress-bar-custom">
              <div 
                className="progress-fill" 
                style={{ 
                  width: `${getApprovalRate()}%`,
                  backgroundColor: '#28a745'
                }}
              ></div>
            </div>
          </div>
          
          <div className="progress-item">
            <div className="progress-label">
              <span>Pending</span>
              <span>{analytics.pendingRequests}</span>
            </div>
            <div className="progress-bar-custom">
              <div 
                className="progress-fill" 
                style={{ 
                  width: `${getPendingRate()}%`,
                  backgroundColor: '#ffc107'
                }}
              ></div>
            </div>
          </div>
          
          <div className="progress-item">
            <div className="progress-label">
              <span>Rejected</span>
              <span>{analytics.rejectedRequests}</span>
            </div>
            <div className="progress-bar-custom">
              <div 
                className="progress-fill" 
                style={{ 
                  width: `${analytics.totalRequests > 0 ? (analytics.rejectedRequests / analytics.totalRequests) * 100 : 0}%`,
                  backgroundColor: '#dc3545'
                }}
              ></div>
            </div>
          </div>
        </div>

        <div className="summary-card">
          <h6><i className="fas fa-info-circle me-2"></i>Key Insights</h6>
          <ul className="list-unstyled">
            <li className="mb-2">
              <strong>Most Popular Leave Type:</strong><br />
              <span className="text-muted">{analytics.mostCommonLeaveType}</span>
            </li>
            <li className="mb-2">
              <strong>Approval Rate:</strong><br />
              <span className="text-muted">{getApprovalRate()}% of requests approved</span>
            </li>
            <li className="mb-2">
              <strong>Average Duration:</strong><br />
              <span className="text-muted">{analytics.averageLeaveDays} days per request</span>
            </li>
            <li>
              <strong>Total Requests:</strong><br />
              <span className="text-muted">{analytics.totalRequests} in selected period</span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  );
}

export default LeaveAnalytics;
