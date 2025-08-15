using System;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace MyApiBackend.Models
{
    public class LeaveRequest
    {
        [Key]
        public int Id { get; set; }

        [Required]
        public string EmpName { get; set; } = string.Empty;

        public string Subject { get; set; } = string.Empty;

        public string Text { get; set; } = string.Empty;

        public string ParentUkid { get; set; } = string.Empty;

        public string Status { get; set; } = "PENDING";

        [DataType(DataType.Date)]
        public DateTime AddedDate { get; set; } = DateTime.Now;

        public int LeaveDays { get; set; }

        public string Position { get; set; } = string.Empty;

        // New fields to match frontend
        public string LeaveType { get; set; } = "sick";

        [DataType(DataType.Date)]
        public DateTime FromDate { get; set; }

        [DataType(DataType.Date)]
        public DateTime ToDate { get; set; }

        public string Reason { get; set; } = string.Empty;

        // Employee ID for better relationships
        public int? EmployeeId { get; set; }
        
        [ForeignKey("EmployeeId")]
        public virtual Employee? Employee { get; set; }

        [DataType(DataType.DateTime)]
        public DateTime CreatedDate { get; set; } = DateTime.Now;

        [DataType(DataType.DateTime)]
        public DateTime UpdatedDate { get; set; } = DateTime.Now;
    }
}
