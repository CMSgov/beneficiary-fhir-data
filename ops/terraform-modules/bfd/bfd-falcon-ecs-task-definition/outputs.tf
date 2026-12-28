output "task_definition_arn" {
  description = "ARN of the ECS Task Definition."
  value       = aws_ecs_task_definition.task.arn
}

output "task_definition_family" {
  description = "Family name of the ECS Task Definition."
  value       = aws_ecs_task_definition.task.family
}

output "task_definition_revision" {
  description = "Revision number of the ECS Task Definition."
  value       = aws_ecs_task_definition.task.revision
}
