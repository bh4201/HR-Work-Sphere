using Microsoft.AspNetCore.Mvc;

namespace MyApiBackend.Controllers
{
    [ApiController]
    [Route("api")]
    public class DashboardController : ControllerBase
    {
        [HttpGet("dashboard-stats")]
        public IActionResult GetDashboardStats()
        {
            var stats = new
            {
                totalEmployees = 150,
                activeProjects = 25,
                completedTasks = 1240,
                pendingRequests = 8
            };

            return Ok(stats);
        }

        [HttpGet("department-summary")]
        public IActionResult GetDepartmentSummary()
        {
            var departmentSummary = new
            {
                development = 45,
                qaTesting = 15,
                networking = 8,
                hrTeam = 12,
                security = 6,
                sealsMarket = 20
            };

            return Ok(departmentSummary);
        }
    }
}
